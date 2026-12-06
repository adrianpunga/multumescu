package dev.ipath.multumescu.support;

import com.jayway.jsonpath.JsonPath;
import java.net.CookieManager;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;

import static org.junit.jupiter.api.Assertions.assertEquals;

public class TestBrowser {
    private final HttpClient client = HttpClient.newBuilder()
            .cookieHandler(new CookieManager())
            .connectTimeout(Duration.ofSeconds(10)).build();
    private String csrfHeader;
    private String csrfToken;

    public void signIn(URI base, String subject) throws Exception {
        var login = HttpRequest.newBuilder(base.resolve("/__test/login?subject=" + subject))
                .timeout(Duration.ofSeconds(15)).GET().build();
        assertEquals(204, send(login).statusCode());
        refreshCsrf(base);
    }

    public void refreshCsrf(URI base) throws Exception {
        var csrf = send(HttpRequest.newBuilder(base.resolve("/api/v1/auth/csrf"))
                .timeout(Duration.ofSeconds(15)).GET().build());
        assertEquals(200, csrf.statusCode(), csrf.body());
        csrfHeader = JsonPath.read(csrf.body(), "$.headerName");
        csrfToken = JsonPath.read(csrf.body(), "$.token");
    }

    public java.net.http.WebSocket connectSocket(URI uri, java.net.http.WebSocket.Listener listener) {
        return client.newWebSocketBuilder().buildAsync(uri, listener).join();
    }

    public HttpResponse<String> sendMutation(HttpRequest.Builder request) throws Exception {
        return send(request.header(csrfHeader, csrfToken).build());
    }

    public HttpResponse<String> send(HttpRequest request) throws Exception {
        return client.send(request, HttpResponse.BodyHandlers.ofString());
    }
}
