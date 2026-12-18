package dev.ipath.multumescu.listing;

import com.jayway.jsonpath.JsonPath;
import dev.ipath.multumescu.account.AccountProvisioning;
import dev.ipath.multumescu.support.TestBrowser;
import dev.ipath.multumescu.support.TestSignInConfiguration;
import org.springframework.context.annotation.Import;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import java.net.http.*;
import java.time.Duration;
import java.util.*;
import java.util.concurrent.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;
import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = {"spring.docker.compose.enabled=false", "server.servlet.session.cookie.secure=false",
                "spring.profiles.active=google", "GOOGLE_CLIENT_ID=multumescu-test-client",
                "GOOGLE_CLIENT_SECRET=test-only"})
@Import(TestSignInConfiguration.class)
@Testcontainers
class ListingApiIT {
    @TempDir
    static Path photoDirectory;

    @DynamicPropertySource
    static void photoStorage(DynamicPropertyRegistry registry) {
        registry.add("multumescu.photos.directory", () -> photoDirectory.toString());
    }
    @Container
    @ServiceConnection
    static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer("postgres:18.6");

    @LocalServerPort
    private int port;
    @Autowired
    private JdbcTemplate jdbc;
    @Autowired
    private AccountProvisioning accounts;
    @Autowired
    private dev.ipath.multumescu.chat.ChatMessages chat;
    @Autowired
    private dev.ipath.multumescu.account.EmailCredentials emailCredentials;
    @Autowired
    private dev.ipath.multumescu.account.EmailRecovery emailRecovery;
    @org.springframework.test.context.bean.override.mockito.MockitoBean
    private dev.ipath.multumescu.account.RecoveryLinkDelivery delivery;
    private final TestBrowser browser = new TestBrowser();
    private static final String BODY = """
            {"title":"Chair","description":"A sturdy used chair","category":"Furniture",
             "condition":"GOOD","priceCredits":10,"locality":"Bucharest"}
            """;

    @BeforeEach
    void clean() throws Exception {
        jdbc.update("DELETE FROM multumescu.listing");
        browser.signIn(base(), "listing-test-owner");
    }


    @Test
    void priceOptionsArePublicAndNotCached() throws Exception {
        var response = new TestBrowser().send(HttpRequest.newBuilder(
                base().resolve("/api/v1/listing-price-options")).GET().build());
        assertEquals(200, response.statusCode(), response.body());
        assertEquals(List.of(0, 10, 50, 100, 500), JsonPath.read(response.body(), "$"));
        assertEquals("no-store", response.headers().firstValue("Cache-Control").orElseThrow());
    }

    @ParameterizedTest
    @ValueSource(longs = {0, 10, 50, 100, 500})
    void eachConfiguredPriceCanBePublished(long price) throws Exception {
        var created = call("POST", "", pricedBody(price), null);
        assertEquals(201, created.statusCode(), created.body());
        assertEquals(price, ((Number) JsonPath.read(created.body(), "$.priceCredits")).longValue());
    }

    @ParameterizedTest
    @ValueSource(longs = {1, 20, 25, 501})
    void unsupportedPricesAreRejectedWithoutListingsOrRewards(long price) throws Exception {
        String balanceBefore = walletBalance(browser);
        var rejected = call("POST", "", pricedBody(price), null);
        assertProblem(rejected, 400);
        assertEquals(List.of("priceCredits"), JsonPath.read(rejected.body(), "$.errors[*].field"));
        assertEquals(List.of(0, 10, 50, 100, 500), JsonPath.read(rejected.body(), "$.allowedPrices"));
        assertEquals(0, jdbc.queryForObject("SELECT count(*) FROM multumescu.listing", Integer.class));
        assertEquals(balanceBefore, walletBalance(browser));
    }

    @Test
    void legacyPriceRemainsReadableAndMustBeConvertedOnEdit() throws Exception {
        String id = createLegacyListing(20);
        String balanceBefore = walletBalance(browser);
        var existing = call(new TestBrowser(), "GET", "/" + id, null, null);
        assertEquals(200, existing.statusCode(), existing.body());
        assertEquals(20, (int) JsonPath.read(existing.body(), "$.priceCredits"));

        var rejected = call("PUT", "/" + id, pricedBody(20).replace("Chair", "Rejected title"), "\"0\"");
        assertProblem(rejected, 400);
        assertEquals("priceCredits", JsonPath.read(rejected.body(), "$.errors[0].field"));
        var unchanged = call("GET", "/" + id, null, null);
        assertEquals("Chair", field(unchanged, "title"));
        assertEquals(20, (int) JsonPath.read(unchanged.body(), "$.priceCredits"));
        assertEquals("\"0\"", unchanged.headers().firstValue("ETag").orElseThrow());

        var other = new TestBrowser();
        other.signIn(base(), "legacy-price-other-" + UUID.randomUUID());
        assertProblem(call(other, "PUT", "/" + id, pricedBody(20), "\"0\""), 403);
        var converted = call("PUT", "/" + id, pricedBody(50), "\"0\"");
        assertEquals(200, converted.statusCode(), converted.body());
        assertEquals(50, (int) JsonPath.read(converted.body(), "$.priceCredits"));
        assertEquals("\"1\"", converted.headers().firstValue("ETag").orElseThrow());
        assertProblem(call("PUT", "/" + id, pricedBody(20), "\"0\""), 412);
        assertEquals(balanceBefore, walletBalance(browser));
    }

    @Test
    void legacyPriceCanStillBeFoundAndPurchasedAtItsStoredValue() throws Exception {
        String id = createLegacyListing(20);
        var found = call(new TestBrowser(), "GET", "?minPriceCredits=20&maxPriceCredits=20", null, null);
        assertEquals(200, found.statusCode(), found.body());
        assertEquals(List.of(id), JsonPath.read(found.body(), "$.content[*].id"));

        var buyer = new TestBrowser();
        buyer.signIn(base(), "legacy-price-buyer-" + UUID.randomUUID());
        for (int count = 0; count < 2; count++) {
            assertEquals(201, call(buyer, "POST", "", BODY, null).statusCode());
        }
        assertEquals("20", walletBalance(buyer));
        var checkout = buyer.sendMutation(reservationWrite(
                base().resolve("/api/v1/reservation-requests/checkout"),
                "POST", "{\"items\":{\"" + id + "\":20}}"));
        assertEquals(204, checkout.statusCode(), checkout.body());
        assertEquals("0", walletBalance(buyer));
        var requests = buyer.send(HttpRequest.newBuilder(
                base().resolve("/api/v1/reservation-requests")).GET().build());
        assertEquals(id, JsonPath.read(requests.body(), "$.content[0].listingId"));
        assertEquals(20, (int) JsonPath.read(requests.body(), "$.content[0].purchasePrice"));
    }

    @Test
    void googleAuthorizationStartsWithOidcRedirect() throws Exception {
        var response = new TestBrowser().send(HttpRequest.newBuilder(
                base().resolve("/oauth2/authorization/google")).GET().build());
        assertEquals(302, response.statusCode(), response.body());
        URI destination = URI.create(response.headers().firstValue("Location").orElseThrow());
        assertEquals("https", destination.getScheme());
        assertEquals("accounts.google.com", destination.getHost());
        assertTrue(destination.getQuery().contains("client_id=multumescu-test-client"));
        assertTrue(destination.getQuery().contains("scope=openid"));
        assertTrue(destination.getQuery().contains("email"));
        assertTrue(destination.getQuery().contains("state="));
        assertTrue(destination.getQuery().contains("nonce="));
    }

    @Test
    void publicReadsAndProtectedWritesEnforceSessionCsrfAndOwnership() throws Exception {
        var anonymous = new TestBrowser();
        assertEquals(200, call(anonymous, "GET", "", null, null).statusCode());
        var withoutCsrf = HttpRequest.newBuilder(base().resolve("/api/v1/listings"))
                .timeout(Duration.ofSeconds(15))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(BODY)).build();
        assertEquals(401, anonymous.send(withoutCsrf).statusCode());
        assertEquals(403, browser.send(withoutCsrf).statusCode());

        var created = call("POST", "", BODY, null);
        assertEquals(201, created.statusCode(), created.body());
        String path = "/" + field(created, "id");
        assertEquals(200, call(anonymous, "GET", path, null, null).statusCode());

        var other = new TestBrowser();
        other.signIn(base(), "listing-test-other-account");
        assertProblem(call(other, "PUT", path, BODY, "\"0\""), 403);
        assertProblem(call(other, "DELETE", path, null, "\"0\""), 403);

        var me = HttpRequest.newBuilder(base().resolve("/api/v1/auth/me"))
                .timeout(Duration.ofSeconds(15)).GET().build();
        assertEquals(accounts.findOrCreate("https://accounts.google.com", "listing-test-owner").toString(),
                field(browser.send(me), "id"));
        var logout = HttpRequest.newBuilder(base().resolve("/api/v1/auth/logout"))
                .timeout(Duration.ofSeconds(15)).POST(HttpRequest.BodyPublishers.noBody());
        assertEquals(204, browser.sendMutation(logout).statusCode());
        assertEquals(401, browser.send(me).statusCode());
    }

    @Test
    void completeCrudLifecycleAndConditionalWrites() throws Exception {
        var created = call("POST", "", BODY, null);
        assertEquals(201, created.statusCode());
        String id = field(created, "id");
        String etag = created.headers().firstValue("ETag").orElseThrow();
        assertEquals("\"0\"", etag);
        assertEquals("/api/v1/listings/" + id, created.headers().firstValue("Location").orElseThrow());
        var found = call("GET", "/" + id, null, null);
        assertEquals(200, found.statusCode());
        assertEquals("Chair", field(found, "title"));
        assertEquals(field(created, "createdAt"), field(found, "createdAt"));
        assertNotNull(field(found, "createdAt"));
        var updated = call("PUT", "/" + id, BODY.replace("Chair", "Desk"), etag);
        assertEquals(200, updated.statusCode());
        assertEquals("Desk", field(updated, "title"));
        assertEquals("\"1\"", updated.headers().firstValue("ETag").orElseThrow());
        assertEquals(field(created, "createdAt"), field(updated, "createdAt"));
        assertEquals(412, call("PUT", "/" + id, BODY, etag).statusCode());
        assertEquals(412, call("DELETE", "/" + id, null, etag).statusCode());
        var deleted = call("DELETE", "/" + id, null, "\"1\"");
        assertEquals(204, deleted.statusCode());
        assertEquals("", deleted.body());
        assertEquals(404, call("GET", "/" + id, null, null).statusCode());
    }

    @Test
    void combinesAccentInsensitiveSearchAndFiltersBeforePagination() throws Exception {
        assertEquals(201, call("POST", "", BODY.replace("Chair", "Scaun")
                .replace("A sturdy used chair", "Din lemn de fag")
                .replace("Furniture", "Mobilier").replace("Bucharest", "București"), null).statusCode());
        assertEquals(201, call("POST", "", BODY.replace("A sturdy used chair", "Scaun din fag")
                .replace("Furniture", "Mobilier").replace("Bucharest", "București"), null).statusCode());
        assertEquals(201, call("POST", "", BODY.replace("Chair", "Scaun Cluj"), null).statusCode());

        String filters = "q=SCAUN&category=mobilier&locality=BUCURESTI&condition=GOOD"
                + "&minPriceCredits=10&maxPriceCredits=10&size=1&sort=title&direction=ASC";
        var first = call("GET", "?" + filters, null, null);
        assertEquals(200, first.statusCode(), first.body());
        assertEquals(2, (int) JsonPath.read(first.body(), "$.totalElements"));
        assertEquals("Chair", JsonPath.read(first.body(), "$.content[0].title"));
        var second = call("GET", "?page=1&" + filters, null, null);
        assertEquals("Scaun", JsonPath.read(second.body(), "$.content[0].title"));
        assertEquals(0, (int) JsonPath.read(call("GET", "?q=%25_", null, null).body(), "$.totalElements"));
        assertProblem(call("GET", "?minPriceCredits=21&maxPriceCredits=20", null, null), 400);
        assertProblem(call("GET", "?minPriceCredits=-1", null, null), 400);
    }

    @Test
    void paginationHasStableContractAndSort() throws Exception {
        for (String title : List.of("C", "A", "B")) {
            assertEquals(201, call("POST", "", BODY.replace("Chair", title), null).statusCode());
        }
        var response = call("GET", "?page=1&size=2&sort=title&direction=ASC", null, null);
        assertEquals(200, response.statusCode());
        assertEquals(3, (int) JsonPath.read(response.body(), "$.totalElements"));
        assertEquals(2, (int) JsonPath.read(response.body(), "$.totalPages"));
        assertEquals("C", JsonPath.read(response.body(), "$.content[0].title"));
        assertEquals(true, JsonPath.read(response.body(), "$.last"));
        var empty = call("GET", "?page=10&size=2", null, null);
        assertEquals(200, empty.statusCode());
        assertEquals(0, (int) JsonPath.read(empty.body(), "$.content.length()"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"page=-1", "size=0", "size=101", "sort=description", "direction=SIDEWAYS", "page=100001", "page=abc"})
    void rejectsInvalidPageParameters(String query) throws Exception {
        assertProblem(call("GET", "?" + query, null, null), 400);
    }

    @ParameterizedTest
    @ValueSource(strings = {"{}", "null", "{", "{\"title\":\"\"}"})
    void invalidBodiesAreProblems(String body) throws Exception {
        assertProblem(call("POST", "", body, null), 400);
        assertEquals(0, jdbc.queryForObject("SELECT count(*) FROM multumescu.listing", Integer.class));
    }

    @Test
    void validationIncludesFieldErrorsWithoutRejectedValues() throws Exception {
        var response = call("POST", "", BODY.replace("\"Chair\"", "\" \"").replace(":10", ":-1"), null);
        assertProblem(response, 400);
        List<String> fields = JsonPath.read(response.body(), "$.errors[*].field");
        assertTrue(fields.containsAll(List.of("title", "priceCredits")));
        assertFalse(response.body().contains("rejectedValue"));
    }

    @Test
    void invalidEnumsLengthsAndNullPriceAreRejected() throws Exception {
        for (String body : List.of(BODY.replace("GOOD", "UNKNOWN"),
                BODY.replace("Chair", "x".repeat(161)), BODY.replace(":10", ":null"),
                BODY.replace(":10", ":20.5"), BODY.replace("\"GOOD\"", "0"),
                BODY.replace("{", "{\"id\":\"client-assigned\","),
                BODY.replace("{", "{\"ownerId\":\"client-assigned\","),
                BODY.replace(":10", ":9223372036854775808"))) {
            assertProblem(call("POST", "", body, null), 400);
        }
    }

    @Test
    void invalidPaginationIncludesParameterErrors() throws Exception {
        var response = call("GET", "?size=101", null, null);
        assertProblem(response, 400);
        assertEquals("size", JsonPath.read(response.body(), "$.errors[0].field"));
    }

    @Test
    void requiresExactVersionForMutations() throws Exception {
        String id = field(call("POST", "", BODY, null), "id");
        assertProblem(call("PUT", "/" + id, BODY, null), 428);
        assertProblem(call("DELETE", "/" + id, null, null), 428);
        for (String tag : List.of("*", "0", "W/\"0\"", "\"0\", \"1\"", "\"9223372036854775808\"")) {
            assertProblem(call("PUT", "/" + id, BODY, tag), 400);
        }
        assertEquals(200, call("GET", "/" + id, null, null).statusCode());
    }

    @Test
    void missingIdsAndMalformedIdsHaveDistinctErrors() throws Exception {
        String path = "/" + UUID.randomUUID();
        assertProblem(call("GET", path, null, null), 404);
        assertProblem(call("PUT", path, BODY, "\"0\""), 404);
        assertProblem(call("DELETE", path, null, "\"0\""), 404);
        assertProblem(call("GET", "/not-a-uuid", null, null), 400);
        assertProblem(call("PATCH", path, BODY, null), 405);
    }

    @Test
    void concurrentUpdatesAllowOnlyOneWriter() throws Exception {
        String id = field(call("POST", "", BODY, null), "id");
        CountDownLatch ready = new CountDownLatch(2);
        CountDownLatch start = new CountDownLatch(1);
        try (var executor = Executors.newFixedThreadPool(2)) {
            List<Future<Integer>> results = new ArrayList<>();
            for (String title : List.of("One", "Two")) {
                results.add(executor.submit(() -> {
                    ready.countDown();
                    if (!start.await(10, TimeUnit.SECONDS)) throw new TimeoutException();
                    return call("PUT", "/" + id, BODY.replace("Chair", title), "\"0\"").statusCode();
                }));
            }
            assertTrue(ready.await(10, TimeUnit.SECONDS));
            start.countDown();
            var codes = List.of(results.get(0).get(20, TimeUnit.SECONDS), results.get(1).get(20, TimeUnit.SECONDS));
            assertTrue(codes.containsAll(List.of(200, 412)), codes.toString());
        }
        assertEquals(1, (int) JsonPath.read(call("GET", "/" + id, null, null).body(), "$.version"));
    }

    @Test
    void databaseRejectsNegativeCreditsEvenWithoutApiValidation() {
        assertThrows(DataIntegrityViolationException.class, () -> jdbc.update("""
                INSERT INTO multumescu.listing
                    (id,owner_id,title,description,category,item_condition,price_credits,locality,created_at,updated_at)
                VALUES (?, ?, 'Chair', 'Description', 'Furniture', 'GOOD', -1, 'Bucharest', now(), now())
                """, UUID.randomUUID(), accounts.findOrCreate("test", "constraint-owner")));
        assertEquals(0, jdbc.queryForObject("SELECT count(*) FROM multumescu.listing", Integer.class));
    }

    @Test
    void myListingsRequiresAuthenticationAndPaginatesOnlyTheCurrentOwnersListings() throws Exception {
        var other = new TestBrowser();
        other.signIn(base(), "my-listings-other-owner");
        assertEquals(201, call(other, "POST", "", BODY, null).statusCode());
        var first = call("POST", "", BODY, null);
        var second = call("POST", "", BODY, null);
        assertEquals(201, first.statusCode());
        assertEquals(201, second.statusCode());

        assertEquals(401, call(new TestBrowser(), "GET", "/mine", null, null).statusCode());
        var page = call("GET", "/mine?size=1", null, null);
        assertEquals(200, page.statusCode(), page.body());
        assertEquals(2, (int) JsonPath.read(page.body(), "$.totalElements"));
        var next = call("GET", "/mine?size=1&page=1", null, null);
        assertEquals(200, next.statusCode(), next.body());
        assertEquals(Set.of(field(first, "id"), field(second, "id")),
                Set.of(JsonPath.read(page.body(), "$.content[0].id"),
                        JsonPath.read(next.body(), "$.content[0].id")));
    }

    private HttpResponse<String> call(String method, String path, String body, String etag) throws Exception {
        return call(browser, method, path, body, etag);
    }

    @Test
    void ownerUploadsPhotoAndAnonymousClientCanReadItsThumbnail() throws Exception {
        var listing = call("POST", "", BODY, null);
        assertEquals(201, listing.statusCode());
        String id = field(listing, "id");
        String gallery = "/api/v1/listings/" + id + "/photos";
        var anonymous = new TestBrowser();
        var other = new TestBrowser();
        other.signIn(base(), "photo-test-other-account");

        var encoded = new ByteArrayOutputStream();
        assertTrue(ImageIO.write(new BufferedImage(1000, 600, BufferedImage.TYPE_INT_RGB), "png", encoded));
        byte[] image = encoded.toByteArray();
        assertEquals(401, anonymous.send(photoUpload(gallery, image).build()).statusCode());
        assertProblem(other.sendMutation(photoUpload(gallery, image)), 403);
        assertProblem(browser.sendMutation(photoUpload(gallery, new byte[]{1, 2, 3})), 400);
        var uploaded = browser.sendMutation(photoUpload(gallery, image));
        assertEquals(201, uploaded.statusCode(), uploaded.body());
        String photoId = field(uploaded, "id");
        assertEquals(0, (Integer) JsonPath.read(uploaded.body(), "$.position"));

        var galleryResponse = anonymous.send(HttpRequest.newBuilder(base().resolve(gallery)).GET().build());
        assertEquals(200, galleryResponse.statusCode());
        assertEquals(photoId, JsonPath.read(galleryResponse.body(), "$[0].id"));

        String cover = field(listing, "coverPhotoUrl");
        var thumbnail = HttpClient.newHttpClient().send(
                HttpRequest.newBuilder(base().resolve(cover)).GET().build(),
                HttpResponse.BodyHandlers.ofByteArray());
        assertEquals(200, thumbnail.statusCode());
        assertEquals("image/jpeg", thumbnail.headers().firstValue("Content-Type").orElseThrow());
        assertEquals(480, ImageIO.read(new ByteArrayInputStream(thumbnail.body())).getWidth());
        assertTrue(Files.exists(photoDirectory.resolve(photoId + ".jpg")));

        var second = browser.sendMutation(photoUpload(gallery, image));
        assertEquals(201, second.statusCode(), second.body());
        String secondId = field(second, "id");
        var third = browser.sendMutation(photoUpload(gallery, image));
        assertEquals(201, third.statusCode(), third.body());
        String thirdId = field(third, "id");
        String selectCover = gallery + "/" + thirdId + "/cover";
        assertProblem(other.sendMutation(HttpRequest.newBuilder(base().resolve(selectCover))
                .PUT(HttpRequest.BodyPublishers.noBody())), 403);
        assertProblem(other.sendMutation(HttpRequest.newBuilder(base().resolve(gallery + "/" + thirdId))
                .DELETE()), 403);
        assertEquals(204, browser.sendMutation(HttpRequest.newBuilder(base().resolve(selectCover))
                .PUT(HttpRequest.BodyPublishers.noBody())).statusCode());
        var reordered = anonymous.send(HttpRequest.newBuilder(base().resolve(gallery)).GET().build());
        assertEquals(List.of(thirdId, photoId, secondId), JsonPath.read(reordered.body(), "$[*].id"));

        assertEquals(204, browser.sendMutation(HttpRequest.newBuilder(base().resolve(gallery + "/" + thirdId))
                .DELETE()).statusCode());
        assertFalse(Files.exists(photoDirectory.resolve(thirdId + ".jpg")));
        assertFalse(Files.exists(photoDirectory.resolve(thirdId + "-thumb.jpg")));
        var remaining = anonymous.send(HttpRequest.newBuilder(base().resolve(gallery)).GET().build());
        assertEquals(List.of(photoId, secondId), JsonPath.read(remaining.body(), "$[*].id"));
        assertEquals(404, anonymous.send(HttpRequest.newBuilder(base().resolve(gallery + "/" + thirdId))
                .GET().build()).statusCode());

        assertEquals(204, call("DELETE", "/" + id, null, "\"0\"").statusCode());
        assertFalse(Files.exists(photoDirectory.resolve(photoId + ".jpg")));
        assertEquals(404, anonymous.send(HttpRequest.newBuilder(base().resolve(cover)).GET().build()).statusCode());
    }

    private HttpRequest.Builder photoUpload(String gallery, byte[] image) throws Exception {
        String boundary = "listing-photo-test";
        var body = new ByteArrayOutputStream();
        body.write(("--" + boundary + "\r\n"
                + "Content-Disposition: form-data; name=\"file\"; filename=\"chair.png\"\r\n"
                + "Content-Type: image/png\r\n\r\n").getBytes(StandardCharsets.US_ASCII));
        body.write(image);
        body.write(("\r\n--" + boundary + "--\r\n").getBytes(StandardCharsets.US_ASCII));
        return HttpRequest.newBuilder(base().resolve(gallery)).timeout(Duration.ofSeconds(15))
                .header("Content-Type", "multipart/form-data; boundary=" + boundary)
                .POST(HttpRequest.BodyPublishers.ofByteArray(body.toByteArray()));
    }

    @Test
    void favoritesArePrivateAndDuplicateSavesAreIdempotent() throws Exception {
        var created = call("POST", "", BODY, null);
        String id = field(created, "id");
        URI collection = base().resolve("/api/v1/favorites");
        URI item = base().resolve("/api/v1/favorites/" + id);
        var anonymous = new TestBrowser();
        assertEquals(401, anonymous.send(HttpRequest.newBuilder(collection).GET().build()).statusCode());

        for (int attempt = 0; attempt < 2; attempt++) {
            assertEquals(204, browser.sendMutation(HttpRequest.newBuilder(item)
                    .PUT(HttpRequest.BodyPublishers.noBody())).statusCode());
        }
        var saved = browser.send(HttpRequest.newBuilder(collection).GET().build());
        assertEquals(200, saved.statusCode(), saved.body());
        assertEquals(1, (int) JsonPath.read(saved.body(), "$.totalElements"));
        assertEquals(id, JsonPath.read(saved.body(), "$.content[0].id"));

        var other = new TestBrowser();
        other.signIn(base(), "favorites-other");
        assertEquals(204, other.sendMutation(HttpRequest.newBuilder(item).DELETE()).statusCode());
        var status = browser.send(HttpRequest.newBuilder(item).GET().build());
        assertEquals(true, JsonPath.read(status.body(), "$.saved"));
        assertEquals(204, browser.sendMutation(HttpRequest.newBuilder(item).DELETE()).statusCode());
        var empty = browser.send(HttpRequest.newBuilder(collection).GET().build());
        assertEquals(0, (int) JsonPath.read(empty.body(), "$.totalElements"));
    }

    @Test
    void onlyRequesterCanConfirmAcceptedHandoverAndDeliveryClosesListing() throws Exception {
        var created = call("POST", "", BODY, null);
        assertEquals(201, created.statusCode(), created.body());
        String listingId = field(created, "id");
        var requester = new TestBrowser();
        requester.signIn(base(), "handover-requester");
        var other = new TestBrowser();
        other.signIn(base(), "handover-other");
        URI collection = base().resolve("/api/v1/reservation-requests");
        String requestBody = "{\"listingId\":\"" + listingId + "\"}";
        assertEquals(204, requester.sendMutation(reservationWrite(collection, "POST", requestBody)).statusCode());
        var requests = requester.send(HttpRequest.newBuilder(collection).GET().build());
        assertEquals(200, requests.statusCode(), requests.body());
        String id = JsonPath.read(requests.body(), "$.content[0].id");
        URI inbox = base().resolve("/api/v1/notifications");
        var ownerInbox = browser.send(HttpRequest.newBuilder(inbox).GET().build());
        assertEquals(200, ownerInbox.statusCode(), ownerInbox.body());
        assertEquals(id, JsonPath.read(ownerInbox.body(), "$.content[0].requestId"));
        assertEquals("PENDING", JsonPath.read(ownerInbox.body(), "$.content[0].event"));
        String notificationId = JsonPath.read(ownerInbox.body(), "$.content[0].id");
        URI read = URI.create(inbox + "/" + notificationId + "/read");
        assertEquals(404, other.sendMutation(HttpRequest.newBuilder(read)
                .PUT(HttpRequest.BodyPublishers.noBody())).statusCode());
        assertEquals(204, browser.sendMutation(HttpRequest.newBuilder(read)
                .PUT(HttpRequest.BodyPublishers.noBody())).statusCode());
        var unread = browser.send(HttpRequest.newBuilder(URI.create(inbox + "/unread-count")).GET().build());
        assertEquals(0, (int) JsonPath.read(unread.body(), "$.count"));
        URI request = URI.create(collection + "/" + id);
        String delivered = "{\"status\":\"DELIVERED\"}";
        assertProblem(requester.sendMutation(reservationWrite(request, "PATCH", delivered)), 409);
        assertEquals(204, browser.sendMutation(reservationWrite(request, "PATCH",
                "{\"status\":\"ACCEPTED\"}")).statusCode());
        assertProblem(browser.sendMutation(reservationWrite(request, "PATCH", delivered)), 403);
        assertProblem(other.sendMutation(reservationWrite(request, "PATCH", delivered)), 404);
        assertEquals(204, requester.sendMutation(reservationWrite(request, "PATCH", delivered)).statusCode());
        var ownerAfterDelivery = browser.send(HttpRequest.newBuilder(inbox).GET().build());
        assertEquals("DELIVERED", JsonPath.read(ownerAfterDelivery.body(), "$.content[0].event"));
        var requesterInbox = requester.send(HttpRequest.newBuilder(inbox).GET().build());
        assertEquals(List.of("ACCEPTED"), JsonPath.read(requesterInbox.body(), "$.content[*].event"));
        assertProblem(requester.sendMutation(reservationWrite(request, "PATCH",
                "{\"status\":\"CANCELLED\"}")), 409);
        assertProblem(other.sendMutation(reservationWrite(collection, "POST", requestBody)), 409);

        var availability = new TestBrowser().send(HttpRequest.newBuilder(
                URI.create(collection + "/availability?listingIds=" + listingId)).GET().build());
        assertEquals(200, availability.statusCode(), availability.body());
        assertEquals(Boolean.TRUE, JsonPath.read(availability.body(), "$[0].delivered"));
        assertEquals(Boolean.FALSE, JsonPath.read(availability.body(), "$[0].reserved"));

        var availableListing = call("POST", "", BODY, null);
        assertEquals(201, availableListing.statusCode(), availableListing.body());
        var catalog = call(new TestBrowser(), "GET", "?size=1", null, null);
        assertEquals(200, catalog.statusCode(), catalog.body());
        assertEquals(1, (int) JsonPath.read(catalog.body(), "$.totalElements"));
        assertEquals(field(availableListing, "id"), JsonPath.read(catalog.body(), "$.content[0].id"));
        assertEquals(200, call(new TestBrowser(), "GET", "/" + listingId, null, null).statusCode());
    }

    @Test
    void onlyOneBuyerCanCheckoutAndSellerIsCreditedOnReceipt() throws Exception {
        var listing = call("POST", "", BODY, null);
        assertEquals(201, listing.statusCode(), listing.body());
        var first = new TestBrowser();
        var second = new TestBrowser();
        first.signIn(base(), "checkout-first");
        second.signIn(base(), "checkout-second");
        for (var buyer : List.of(first, second)) {
            assertEquals(201, call(buyer, "POST", "", BODY, null).statusCode());
            assertEquals("10", walletBalance(buyer));
        }
        String listingId = field(listing, "id");
        URI checkout = base().resolve("/api/v1/reservation-requests/checkout");
        String body = "{\"items\":{\"" + listingId + "\":10}}";
        try (var executor = Executors.newFixedThreadPool(2)) {
            var firstResult = executor.submit(() -> first.sendMutation(reservationWrite(checkout, "POST", body)));
            var secondResult = executor.submit(() -> second.sendMutation(reservationWrite(checkout, "POST", body)));
            int firstStatus = firstResult.get(20, TimeUnit.SECONDS).statusCode();
            int secondStatus = secondResult.get(20, TimeUnit.SECONDS).statusCode();
            assertEquals(List.of(204, 409), java.util.stream.Stream.of(firstStatus, secondStatus).sorted().toList());
            var winner = firstStatus == 204 ? first : second;
            var loser = firstStatus == 204 ? second : first;
            assertEquals("0", walletBalance(winner));
            assertEquals("10", walletBalance(loser));
            URI requests = base().resolve("/api/v1/reservation-requests");
            var response = winner.send(HttpRequest.newBuilder(requests).GET().build());
            String requestId = JsonPath.read(response.body(), "$.content[0].id");
            assertEquals(204, winner.sendMutation(reservationWrite(URI.create(requests + "/" + requestId),
                    "PATCH", "{\"status\":\"DELIVERED\"}")).statusCode());
            var sellerWallet = browser.send(HttpRequest.newBuilder(base().resolve("/api/v1/wallet")).GET().build());
            assertEquals(List.of("10", "10"), JsonPath.read(sellerWallet.body(), "$.entries[0:2].amount"));
        }
    }

    @Test
    void completingProfileAwardsCreditsOnlyOnce() throws Exception {
        var actor = new TestBrowser();
        actor.signIn(base(), "profile-bonus-" + UUID.randomUUID());
        String before = walletBalance(actor);
        String details = """
                {"email":"profile@example.invalid","firstName":"Test","lastName":"Member","phone":"0700000000",
                 "street":"Test Street","streetNumber":"1","locality":"Bucharest","addressDetails":""}
                """;
        var start = new CountDownLatch(1);
        try (var executor = Executors.newVirtualThreadPerTaskExecutor()) {
            Callable<HttpResponse<String>> save = () -> {
                start.await();
                return actor.sendMutation(HttpRequest.newBuilder(base().resolve("/api/v1/profile"))
                        .header("Content-Type", "application/json")
                        .PUT(HttpRequest.BodyPublishers.ofString(details)));
            };
            var first = executor.submit(save);
            var second = executor.submit(save);
            start.countDown();
            for (var pending : List.of(first, second)) {
                var result = pending.get(15, TimeUnit.SECONDS);
                assertEquals(200, result.statusCode(), result.body());
            }
        }
        for (int attempt = 0; attempt < 2; attempt++) {
            var update = HttpRequest.newBuilder(base().resolve("/api/v1/profile"))
                    .header("Content-Type", "application/json")
                    .PUT(HttpRequest.BodyPublishers.ofString(details));
            var result = actor.sendMutation(update);
            assertEquals(200, result.statusCode(), result.body());
        }
        assertEquals(new java.math.BigInteger(before).add(java.math.BigInteger.TEN).toString(), walletBalance(actor));
    }


    @Test
    void contactEmailCanBeEditedWithoutChangingTheGoogleIdentity() throws Exception {
        var actor = new TestBrowser();
        String subject = "contact-" + UUID.randomUUID();
        actor.signIn(base(), subject);
        UUID accountId = accounts.findOrCreate("https://accounts.google.com", subject);
        String identityEmail = subject + "@example.invalid";
        var initial = actor.send(HttpRequest.newBuilder(base().resolve("/api/v1/profile")).GET().build());
        assertEquals(identityEmail, JsonPath.read(initial.body(), "$.email"));

        String body = """
                {"email":"CONTACT@EXAMPLE.INVALID","firstName":"Test","lastName":"Member"}
                """;
        var saved = actor.sendMutation(HttpRequest.newBuilder(base().resolve("/api/v1/profile"))
                .header("Content-Type", "application/json").PUT(HttpRequest.BodyPublishers.ofString(body)));
        assertEquals(200, saved.statusCode(), saved.body());
        assertEquals("contact@example.invalid", JsonPath.read(saved.body(), "$.email"));
        assertEquals(identityEmail, jdbc.queryForObject(
                "SELECT identity_email FROM multumescu.app_user WHERE id = ?", String.class, accountId));

        // A subsequent identity-provider sign-in must not overwrite the contact address.
        actor.signIn(base(), subject);
        var reloaded = actor.send(HttpRequest.newBuilder(base().resolve("/api/v1/profile")).GET().build());
        assertEquals("contact@example.invalid", JsonPath.read(reloaded.body(), "$.email"));
        for (String email : List.of("", "not-an-email")) {
            var invalid = actor.sendMutation(HttpRequest.newBuilder(base().resolve("/api/v1/profile"))
                    .header("Content-Type", "application/json").PUT(HttpRequest.BodyPublishers.ofString(
                            body.replace("CONTACT@EXAMPLE.INVALID", email))));
            assertEquals(400, invalid.statusCode(), invalid.body());
        }
        var other = new TestBrowser();
        other.signIn(base(), "other-contact-" + UUID.randomUUID());
        var otherProfile = other.send(HttpRequest.newBuilder(base().resolve("/api/v1/profile")).GET().build());
        assertNotEquals("contact@example.invalid", JsonPath.read(otherProfile.body(), "$.email"));
    }
    @Test
    void emailVerificationAndResetTokensAreSingleUse() throws Exception {
        String email = UUID.randomUUID() + "@example.invalid";
        String verification = UUID.randomUUID().toString();
        emailCredentials.register(email, "initial-test-hash", verification);
        assertTrue(emailCredentials.findVerified(email).isEmpty());
        var start = new CountDownLatch(1);
        try (var executor = Executors.newVirtualThreadPerTaskExecutor()) {
            Callable<Boolean> verify = () -> {
                start.await();
                return emailCredentials.verify(verification);
            };
            var first = executor.submit(verify);
            var second = executor.submit(verify);
            start.countDown();
            assertNotEquals(first.get(15, TimeUnit.SECONDS), second.get(15, TimeUnit.SECONDS));
        }
        assertFalse(emailCredentials.verify(verification));
        assertEquals("initial-test-hash", emailCredentials.findVerified(email).orElseThrow().passwordHash());
        String reset = UUID.randomUUID().toString();
        emailCredentials.requestReset(email, reset);
        assertTrue(emailCredentials.reset(reset, "replacement-test-hash"));
        assertFalse(emailCredentials.reset(reset, "reused-test-hash"));
        assertEquals("replacement-test-hash", emailCredentials.findVerified(email).orElseThrow().passwordHash());
    }

    @Test
    void sharesLoginAndDeliversChatAcrossTwoApplicationInstances() throws Exception {
        var created = call("POST", "", BODY, null);
        assertEquals(201, created.statusCode());
        UUID listing = UUID.fromString(field(created, "id"));
        try (var replica = new org.springframework.boot.builder.SpringApplicationBuilder(
                dev.ipath.multumescu.MultumescuApplication.class,
                dev.ipath.multumescu.support.TestSignInConfiguration.class)
                .run("--server.port=0", "--spring.docker.compose.enabled=false",
                        "--server.servlet.session.cookie.secure=false",
                        "--spring.datasource.url=" + POSTGRES.getJdbcUrl(),
                        "--spring.datasource.username=" + POSTGRES.getUsername(),
                        "--spring.datasource.password=" + POSTGRES.getPassword(),
                        "--multumescu.photos.directory=" + photoDirectory)) {
            int replicaPort = ((org.springframework.boot.web.server.context.WebServerApplicationContext) replica)
                    .getWebServer().getPort();
            URI replicaBase = URI.create("http://127.0.0.1:" + replicaPort);
            assertEquals(200, browser.send(HttpRequest.newBuilder(
                    replicaBase.resolve("/api/v1/auth/me")).GET().build()).statusCode());
            var received = new CompletableFuture<String>();
            var socket = browser.connectSocket(URI.create("ws://127.0.0.1:" + replicaPort
                    + "/api/v1/chat/live/events"), new WebSocket.Listener() {
                @Override
                public CompletionStage<?> onText(WebSocket webSocket, CharSequence data, boolean last) {
                    if (last) received.complete(data.toString());
                    return CompletableFuture.completedFuture(null);
                }
            });
            try {
                var buyer = new TestBrowser();
                buyer.signIn(base(), "cross-replica-" + UUID.randomUUID());
                var sent = buyer.sendMutation(reservationWrite(
                        base().resolve("/api/v1/chat/listing/" + listing), "POST",
                        "{\"body\":\"Still available?\"}"));
                assertEquals(200, sent.statusCode(), sent.body());
                assertEquals(field(sent, "conversationId"), received.get(10, TimeUnit.SECONDS));
            } finally {
                socket.abort();
            }
        }
    }

    @Test
    void chatPreservesParticipantsHistoryAndMonotonicReadState() throws Exception {
        var created = call("POST", "", BODY, null);
        UUID listing = UUID.fromString(field(created, "id"));
        UUID owner = accounts.findOrCreate("https://accounts.google.com", "listing-test-owner");
        UUID buyer = accounts.findOrCreate("urn:test:chat", UUID.randomUUID().toString());
        UUID stranger = accounts.findOrCreate("urn:test:chat", UUID.randomUUID().toString());
        var sent = chat.sendQuestion(listing, buyer, "Is it available?").orElseThrow();
        assertEquals(owner, sent.recipient());
        assertTrue(chat.find(sent.conversationId(), owner).orElseThrow().unread());
        assertTrue(chat.find(sent.conversationId(), stranger).isEmpty());
        assertTrue(chat.reply(sent.conversationId(), stranger, "Unauthorized").isEmpty());
        var reply = chat.reply(sent.conversationId(), owner, "Yes").orElseThrow();
        assertEquals(buyer, reply.recipient());
        assertEquals(1, chat.inbox(buyer, 0).size());
        assertEquals(sent.conversationId(), chat.findForListing(listing, buyer).orElseThrow().id());
        assertEquals(2, chat.history(sent.conversationId(), buyer, Long.MAX_VALUE).size());
        chat.markRead(sent.conversationId(), buyer, reply.messageId());
        chat.markRead(sent.conversationId(), buyer, sent.messageId());
        assertFalse(chat.find(sent.conversationId(), buyer).orElseThrow().unread());
        chat.markRead(sent.conversationId(), stranger, reply.messageId());
        assertTrue(chat.history(sent.conversationId(), stranger, Long.MAX_VALUE).isEmpty());
    }

    @Test
    void concurrentCheckoutsCannotOverspendOneBuyerBalance() throws Exception {
        var firstListing = call("POST", "", BODY, null);
        var secondListing = call("POST", "", BODY, null);
        var buyer = new TestBrowser();
        buyer.signIn(base(), "single-buyer-" + UUID.randomUUID());
        assertEquals(201, call(buyer, "POST", "", BODY, null).statusCode());
        assertEquals("10", walletBalance(buyer));
        URI checkout = base().resolve("/api/v1/reservation-requests/checkout");
        var start = new CountDownLatch(1);
        try (var executor = Executors.newVirtualThreadPerTaskExecutor()) {
            Callable<Integer> first = () -> {
                start.await();
                return buyer.sendMutation(reservationWrite(checkout, "POST",
                        "{\"items\":{\"" + field(firstListing, "id") + "\":10}}")).statusCode();
            };
            Callable<Integer> second = () -> {
                start.await();
                return buyer.sendMutation(reservationWrite(checkout, "POST",
                        "{\"items\":{\"" + field(secondListing, "id") + "\":10}}")).statusCode();
            };
            var one = executor.submit(first);
            var two = executor.submit(second);
            start.countDown();
            assertEquals(List.of(204, 409), java.util.stream.Stream.of(
                    one.get(15, TimeUnit.SECONDS), two.get(15, TimeUnit.SECONDS)).sorted().toList());
        }
        assertEquals("0", walletBalance(buyer));
    }

    @Test
    void concurrentFavoriteSavesKeepOneEntry() throws Exception {
        String id = field(call("POST", "", BODY, null), "id");
        URI item = base().resolve("/api/v1/favorites/" + id);
        var start = new CountDownLatch(1);
        try (var executor = Executors.newVirtualThreadPerTaskExecutor()) {
            Callable<Integer> save = () -> {
                start.await();
                return browser.sendMutation(HttpRequest.newBuilder(item)
                        .PUT(HttpRequest.BodyPublishers.noBody())).statusCode();
            };
            var first = executor.submit(save);
            var second = executor.submit(save);
            start.countDown();
            assertEquals(204, first.get(15, TimeUnit.SECONDS));
            assertEquals(204, second.get(15, TimeUnit.SECONDS));
        }
        var result = browser.send(HttpRequest.newBuilder(base().resolve("/api/v1/favorites")).GET().build());
        assertEquals(1, (int) JsonPath.read(result.body(), "$.totalElements"));
    }

    @Test
    void passwordResetRevokesBothBrowserSessionsAndOpenChatConnection() throws Exception {
        String email = UUID.randomUUID() + "@example.invalid";
        var encoder = org.springframework.security.crypto.password.Pbkdf2PasswordEncoder.defaultsForSpringSecurity_v5_8();
        String verification = UUID.randomUUID().toString();
        emailCredentials.register(email, encoder.encode("OriginalPassword123"), verification);
        assertTrue(emailCredentials.verify(verification));
        var first = new TestBrowser();
        var second = new TestBrowser();
        first.refreshCsrf(base());
        second.refreshCsrf(base());
        URI login = base().resolve("/api/v1/auth/email/login");
        String body = "{\"email\":\"" + email + "\",\"password\":\"OriginalPassword123\"}";
        for (var actor : List.of(first, second)) {
            assertEquals(204, actor.sendMutation(reservationWrite(login, "POST", body)).statusCode());
            actor.refreshCsrf(base());
            assertEquals(200, actor.send(HttpRequest.newBuilder(base().resolve("/api/v1/auth/me")).GET().build()).statusCode());
        }
        var closed = new CompletableFuture<Integer>();
        var socket = first.connectSocket(URI.create("ws://127.0.0.1:" + port + "/api/v1/chat/live/events"),
                new WebSocket.Listener() {
                    @Override
                    public CompletionStage<?> onClose(WebSocket webSocket, int statusCode, String reason) {
                        closed.complete(statusCode);
                        return CompletableFuture.completedFuture(null);
                    }
                });
        try {
            String reset = UUID.randomUUID().toString();
            emailCredentials.requestReset(email, reset);
            assertTrue(emailCredentials.reset(reset, encoder.encode("ReplacementPassword123")));
            assertEquals(1008, closed.get(10, TimeUnit.SECONDS));
            for (var actor : List.of(first, second)) {
                assertEquals(401, actor.send(HttpRequest.newBuilder(base().resolve("/api/v1/auth/me")).GET().build()).statusCode());
            }
            first.refreshCsrf(base());
            assertEquals(401, first.sendMutation(reservationWrite(login, "POST", body)).statusCode());
            assertEquals(204, first.sendMutation(reservationWrite(login, "POST",
                    body.replace("OriginalPassword123", "ReplacementPassword123"))).statusCode());
        } finally {
            socket.abort();
        }
    }

    @Test
    void failedEmailDeliveryPreservesPreviousRecoveryToken() {
        String email = UUID.randomUUID() + "@example.invalid";
        String verification = UUID.randomUUID().toString();
        emailCredentials.register(email, "test-password-hash", verification);
        assertTrue(emailCredentials.verify(verification));
        String oldToken = UUID.randomUUID().toString();
        emailCredentials.requestReset(email, oldToken);
        org.mockito.Mockito.doThrow(new IllegalStateException("Simulated delivery outage"))
                .when(delivery).send(email, "reset", "new-link");
        assertThrows(IllegalStateException.class,
                () -> emailRecovery.forgot(email, "new-link", "new-digest"));
        assertFalse(emailCredentials.reset("new-digest", "invalid-test-password"));
        assertTrue(emailCredentials.reset(oldToken, "replacement-test-password"));
    }

    @Test
    void repeatedEmailLoginAttemptsAreThrottled() throws Exception {
        var actor = new TestBrowser();
        actor.refreshCsrf(base());
        String body = "{\"email\":\"" + UUID.randomUUID()
                + "@example.invalid\",\"password\":\"InvalidPassword123\"}";
        URI login = base().resolve("/api/v1/auth/email/login");
        for (int attempt = 0; attempt < 10; attempt++) {
            assertEquals(401, actor.sendMutation(reservationWrite(login, "POST", body)).statusCode());
        }
        assertEquals(429, actor.sendMutation(reservationWrite(login, "POST", body)).statusCode());
    }

    @Test
    void purchaseDetailAndWalletExplainPaymentReceiptAndRefund() throws Exception {
        var buyer = new TestBrowser();
        buyer.signIn(base(), "provenance-buyer-" + UUID.randomUUID());
        assertEquals(201, call(buyer, "POST", "", BODY, null).statusCode());
        var publication = buyer.send(HttpRequest.newBuilder(base().resolve("/api/v1/wallet")).GET().build());
        assertEquals("PUBLICATION_REWARD", JsonPath.read(publication.body(), "$.entries[0].operation"));
        String sellerBefore = walletBalance(browser);
        String listingId = createLegacyListing(5);
        assertEquals(204, buyer.sendMutation(reservationWrite(base().resolve("/api/v1/reservation-requests/checkout"),
                "POST", "{\"items\":{\"" + listingId + "\":5}}")).statusCode());
        var requests = buyer.send(HttpRequest.newBuilder(base().resolve("/api/v1/reservation-requests")).GET().build());
        String requestId = JsonPath.read(requests.body(), "$.content[0].id");
        URI detail = base().resolve("/api/v1/reservation-requests/" + requestId);
        var purchase = buyer.send(HttpRequest.newBuilder(detail).GET().build());
        assertEquals(200, purchase.statusCode(), purchase.body());
        assertEquals(5, (int) JsonPath.read(purchase.body(), "$.purchasePrice"));
        assertEquals(Boolean.FALSE, JsonPath.read(purchase.body(), "$.received"));
        assertEquals(Boolean.TRUE, JsonPath.read(browser.send(HttpRequest.newBuilder(detail).GET().build()).body(), "$.received"));
        var stranger = new TestBrowser();
        stranger.signIn(base(), "provenance-stranger-" + UUID.randomUUID());
        assertEquals(404, stranger.send(HttpRequest.newBuilder(detail).GET().build()).statusCode());
        var pending = browser.send(HttpRequest.newBuilder(base().resolve("/api/v1/wallet")).GET().build());
        assertEquals("5", JsonPath.read(pending.body(), "$.pendingIncoming"));
        var debited = buyer.send(HttpRequest.newBuilder(base().resolve("/api/v1/wallet")).GET().build());
        assertEquals("PURCHASE", JsonPath.read(debited.body(), "$.entries[0].operation"));
        assertEquals(requestId, JsonPath.read(debited.body(), "$.entries[0].referenceId"));
        assertEquals(204, buyer.sendMutation(reservationWrite(detail, "PATCH", "{\"status\":\"DELIVERED\"}")).statusCode());
        assertEquals(409, buyer.sendMutation(reservationWrite(detail, "PATCH", "{\"status\":\"DELIVERED\"}")).statusCode());
        var settled = browser.send(HttpRequest.newBuilder(base().resolve("/api/v1/wallet")).GET().build());
        assertEquals("0", JsonPath.read(settled.body(), "$.pendingIncoming"));
        assertEquals(new java.math.BigInteger(sellerBefore).add(java.math.BigInteger.valueOf(15)).toString(), field(settled, "balance"));
        assertEquals("SALE", JsonPath.read(settled.body(), "$.entries[0].operation"));
        String refundable = createLegacyListing(5);
        assertEquals(204, buyer.sendMutation(reservationWrite(base().resolve("/api/v1/reservation-requests/checkout"),
                "POST", "{\"items\":{\"" + refundable + "\":5}}")).statusCode());
        var afterPurchase = buyer.send(HttpRequest.newBuilder(base().resolve("/api/v1/reservation-requests")).GET().build());
        String refundId = JsonPath.read(afterPurchase.body(), "$.content[0].id");
        URI refund = base().resolve("/api/v1/reservation-requests/" + refundId);
        assertEquals(204, buyer.sendMutation(reservationWrite(refund, "PATCH", "{\"status\":\"CANCELLED\"}")).statusCode());
        assertEquals(409, buyer.sendMutation(reservationWrite(refund, "PATCH", "{\"status\":\"CANCELLED\"}")).statusCode());
        var refunded = buyer.send(HttpRequest.newBuilder(base().resolve("/api/v1/wallet")).GET().build());
        assertEquals("REFUND", JsonPath.read(refunded.body(), "$.entries[0].operation"));

        String version = call("GET", "/" + refundable, null, null).headers().firstValue("ETag").orElseThrow();
        assertEquals(200, call("PUT", "/" + refundable, pricedBody(10), version).statusCode());
        assertEquals("5", field(refunded, "balance"));
    }

    @Test
    void zeroValuePurchaseHasDetailAndCreatesNoZeroLedgerEntries() throws Exception {
        var buyer = new TestBrowser();
        buyer.signIn(base(), "zero-buyer-" + UUID.randomUUID());
        String listingId = field(call("POST", "", pricedBody(0), null), "id");
        URI checkout = base().resolve("/api/v1/reservation-requests/checkout");
        assertEquals(204, buyer.sendMutation(reservationWrite(checkout, "POST",
                "{\"items\":{\"" + listingId + "\":0}}")).statusCode());
        var requests = buyer.send(HttpRequest.newBuilder(base().resolve("/api/v1/reservation-requests")).GET().build());
        assertEquals(0, (int) JsonPath.read(requests.body(), "$.content[0].purchasePrice"));

        var purchased = call("GET", "/" + listingId, null, null);
        String version = purchased.headers().firstValue("ETag").orElseThrow();
        assertProblem(call("PUT", "/" + listingId, pricedBody(10), version), 409);
        String id = JsonPath.read(requests.body(), "$.content[0].id");
        assertEquals(204, buyer.sendMutation(reservationWrite(base().resolve("/api/v1/reservation-requests/" + id),
                "PATCH", "{\"status\":\"DELIVERED\"}")).statusCode());
        var wallet = buyer.send(HttpRequest.newBuilder(base().resolve("/api/v1/wallet")).GET().build());
        assertEquals("0", field(wallet, "balance"));
        assertEquals(List.of(), JsonPath.read(wallet.body(), "$.entries"));

        assertProblem(call("PUT", "/" + listingId, pricedBody(10), version), 409);
        assertProblem(call("DELETE", "/" + listingId, null, version), 409);
        assertEquals(0, (int) JsonPath.read(call("GET", "/" + listingId, null, null).body(), "$.priceCredits"));
    }

    @Test
    void deletedListingRetainsConversationAndContext() throws Exception {
        var created = call("POST", "", BODY, null);
        UUID listingId = UUID.fromString(field(created, "id"));
        UUID buyer = accounts.findOrCreate("urn:test:retained-chat", UUID.randomUUID().toString());
        var sent = chat.sendQuestion(listingId, buyer, "Question before deletion").orElseThrow();
        var before = chat.find(sent.conversationId(), buyer).orElseThrow();
        assertEquals(10, before.priceCredits());
        assertEquals(dev.ipath.multumescu.chat.ChatMessages.ListingStatus.AVAILABLE, before.listingStatus());
        assertNotNull(before.lastMessageAt());
        assertEquals("Question before deletion", before.lastMessage());
        var updated = call("PUT", "/" + listingId, pricedBody(50).replace("Chair", "Updated chair"),
                created.headers().firstValue("ETag").orElseThrow());
        assertEquals(200, updated.statusCode(), updated.body());
        assertEquals(204, call("DELETE", "/" + listingId, null,
                updated.headers().firstValue("ETag").orElseThrow()).statusCode());
        var retained = chat.find(sent.conversationId(), buyer).orElseThrow();
        assertEquals("Updated chair", retained.title());
        assertEquals(50, retained.priceCredits());
        assertEquals(dev.ipath.multumescu.chat.ChatMessages.ListingStatus.UNAVAILABLE, retained.listingStatus());
        assertTrue(chat.reply(sent.conversationId(), buyer, "Follow-up after deletion").isPresent());
        assertEquals(2, chat.history(sent.conversationId(), buyer, Long.MAX_VALUE).size());
        assertEquals(sent.conversationId(), chat.findForListing(listingId, buyer).orElseThrow().id());
    }

    @Test
    void unreadConversationCountIncludesEveryInboxPage() throws Exception {
        var owner = new TestBrowser();
        String subject = "many-chats-owner-" + UUID.randomUUID();
        owner.signIn(base(), subject);
        UUID ownerId = accounts.findOrCreate("https://accounts.google.com", subject);
        UUID buyer = accounts.findOrCreate("urn:test:many-chats", UUID.randomUUID().toString());
        var sent = new java.util.ArrayList<dev.ipath.multumescu.chat.ChatMessages.SentMessage>();
        for (int index = 0; index < 22; index++) {
            String listingId = field(call(owner, "POST", "", BODY, null), "id");
            sent.add(chat.sendQuestion(UUID.fromString(listingId), buyer, "Message " + index).orElseThrow());
        }
        assertEquals(22, chat.unreadCount(ownerId));
        assertEquals(21, chat.inbox(ownerId, 0).size());
        assertEquals(2, chat.inbox(ownerId, 1).size());
        var count = owner.send(HttpRequest.newBuilder(base().resolve("/api/v1/chat/unread-count")).GET().build());
        assertEquals(200, count.statusCode(), count.body());
        assertEquals(22, (int) JsonPath.read(count.body(), "$.count"));
        var last = sent.getLast();
        chat.markRead(last.conversationId(), ownerId, last.messageId());
        assertEquals(21, chat.unreadCount(ownerId));
    }


    private static String pricedBody(long price) {
        return BODY.replace("\"priceCredits\":10", "\"priceCredits\":" + price);
    }

    private String createLegacyListing(long price) throws Exception {
        var created = call("POST", "", BODY, null);
        assertEquals(201, created.statusCode(), created.body());
        String id = field(created, "id");
        // Simulate data persisted before tiered pricing, without weakening API validation.
        assertEquals(1, jdbc.update("UPDATE multumescu.listing SET price_credits = ? WHERE id = ?",
                price, UUID.fromString(id)));
        return id;
    }

    private String walletBalance(TestBrowser actor) throws Exception {
        var response = actor.send(HttpRequest.newBuilder(base().resolve("/api/v1/wallet")).GET().build());
        assertEquals(200, response.statusCode(), response.body());
        return field(response, "balance");
    }

    private static HttpRequest.Builder reservationWrite(URI uri, String method, String body) {
        return HttpRequest.newBuilder(uri).header("Content-Type", "application/json")
                .method(method, HttpRequest.BodyPublishers.ofString(body));
    }

    private URI base() {
        return URI.create("http://127.0.0.1:" + port);
    }

    private HttpResponse<String> call(TestBrowser actor, String method, String path, String body, String etag)
            throws Exception {
        var request = HttpRequest.newBuilder(base().resolve("/api/v1/listings" + path))
                .timeout(Duration.ofSeconds(15)).header("Content-Type", "application/json");
        if (etag != null) request.header("If-Match", etag);
        request.method(method, body == null ? HttpRequest.BodyPublishers.noBody() : HttpRequest.BodyPublishers.ofString(body));
        return method.equals("GET") ? actor.send(request.build()) : actor.sendMutation(request);
    }

    private String field(HttpResponse<String> response, String field) {
        return JsonPath.read(response.body(), "$." + field);
    }

    private void assertProblem(HttpResponse<String> response, int status) {
        assertEquals(status, response.statusCode(), response.body());
        assertTrue(response.headers().firstValue("Content-Type").orElse("").startsWith("application/problem+json"));
        assertEquals(status, (int) JsonPath.read(response.body(), "$.status"));
        assertNotNull(JsonPath.read(response.body(), "$.instance"));
    }
}
