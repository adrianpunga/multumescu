package dev.ipath.multumescu.acceptance;

import com.jayway.jsonpath.JsonPath;
import dev.ipath.multumescu.support.TestBrowser;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import java.net.URI;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.jdbc.core.JdbcTemplate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class ListingSteps {
    @LocalServerPort
    private int port;
    @Autowired
    private JdbcTemplate jdbc;
    private final TestBrowser client = new TestBrowser();
    private HttpResponse<String> response;
    private String listingLocation;
    private String listingEtag;

    @Given("an empty listing catalog")
    public void emptyCatalog() throws Exception {
        client.signIn(uri("/"), "acceptance-owner");
        jdbc.update("DELETE FROM multumescu.listing");
    }

    @When("a client submits this listing")
    public void submitListing(String json) throws Exception {
        var request = HttpRequest.newBuilder(uri("/api/v1/listings"))
                .timeout(Duration.ofSeconds(15))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(json));
        response = client.sendMutation(request);
    }

    @Given("a listing titled {string} exists")
    public void createListing(String title) throws Exception {
        submitListing("""
                {"title":"%s","description":"A useful item","category":"Furniture",
                 "condition":"GOOD","priceCredits":10,"locality":"Bucharest"}
                """.formatted(title));
        assertEquals(201, response.statusCode(), response.body());
        listingLocation = response.headers().firstValue("Location").orElseThrow();
        listingEtag = response.headers().firstValue("ETag").orElseThrow();
    }

    @When("a client lists page {int} with size {int} sorted by title")
    public void listPage(int page, int size) throws Exception {
        get("/api/v1/listings?page=%d&size=%d&sort=title&direction=ASC".formatted(page, size));
    }

    @Then("the page contains only {string} out of {int} listings")
    public void pageContains(String title, int total) {
        assertEquals(200, response.statusCode(), response.body());
        assertEquals(List.of(title), JsonPath.read(response.body(), "$.content[*].title"));
        assertEquals(total, (Integer) JsonPath.read(response.body(), "$.totalElements"));
    }

    @When("a client replaces the listing with this data using its original ETag")
    public void updateListing(String json) throws Exception {
        response = client.sendMutation(HttpRequest.newBuilder(uri(listingLocation))
                .timeout(Duration.ofSeconds(15))
                .header("Content-Type", "application/json")
                .header("If-Match", listingEtag)
                .PUT(HttpRequest.BodyPublishers.ofString(json)));
    }

    @When("a client deletes the listing using its original ETag")
    public void deleteListing() throws Exception {
        response = client.sendMutation(HttpRequest.newBuilder(uri(listingLocation))
                .timeout(Duration.ofSeconds(15))
                .header("If-Match", listingEtag)
                .DELETE());
    }

    @When("a client retrieves that listing")
    public void retrieveListing() throws Exception {
        get(listingLocation);
    }

    @Then("the response status is {int}")
    public void responseStatus(int status) {
        assertEquals(status, response.statusCode(), response.body());
    }

    @Then("the response listing has title {string} and version {int}")
    public void listingMatches(String title, int version) {
        assertEquals(title, JsonPath.read(response.body(), "$.title"));
        assertEquals(version, (Integer) JsonPath.read(response.body(), "$.version"));
        assertEquals("\"" + version + "\"", response.headers().firstValue("ETag").orElseThrow());
    }

    private void get(String path) throws Exception {
        response = client.send(HttpRequest.newBuilder(uri(path))
                .timeout(Duration.ofSeconds(15)).GET().build());
    }

    @Then("the listing is created and can be retrieved with title {string}")
    public void listingCanBeRetrieved(String title) throws Exception {
        assertEquals(201, response.statusCode(), response.body());
        String id = JsonPath.read(response.body(), "$.id");
        String location = response.headers().firstValue("Location").orElseThrow();
        assertEquals("/api/v1/listings/" + id, location);
        assertEquals("\"0\"", response.headers().firstValue("ETag").orElseThrow());
        var found = client.send(HttpRequest.newBuilder(uri(location))
                .timeout(Duration.ofSeconds(15)).GET().build());
        assertEquals(200, found.statusCode(), found.body());
        assertEquals(title, JsonPath.read(found.body(), "$.title"));
    }

    @Then("the request is rejected with a validation error for {string}")
    public void validationError(String field) {
        assertEquals(400, response.statusCode(), response.body());
        assertTrue(response.headers().firstValue("Content-Type").orElse("")
                .startsWith("application/problem+json"));
        List<String> fields = JsonPath.read(response.body(), "$.errors[*].field");
        assertTrue(fields.contains(field), response.body());
    }

    @Then("the catalog remains empty")
    public void catalogRemainsEmpty() {
        assertEquals(0L, jdbc.queryForObject("SELECT count(*) FROM multumescu.listing", Long.class));
    }

    private URI uri(String path) {
        return URI.create("http://127.0.0.1:" + port + path);
    }
}
