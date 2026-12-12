package astr.api.config;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class ApiSecurityHeadersFilterTest {

    @Value("${local.server.port}")
    private int port;

    private final HttpClient httpClient = HttpClient.newHttpClient();

    @Test
    void shouldAddSecurityHeadersToApiResponses() throws Exception {
        HttpResponse<String> response = get("/api/v1/nonexistent");

        assertThat(response.statusCode()).isEqualTo(404);
        assertThat(response.headers().firstValue("X-Content-Type-Options")).contains("nosniff");
        assertThat(response.headers().firstValue("X-Frame-Options")).contains("DENY");
        assertThat(response.headers().firstValue("Content-Security-Policy"))
                .contains("default-src 'none'; frame-ancestors 'none'");
        assertThat(response.headers().firstValue("Referrer-Policy")).contains("no-referrer");
        assertThat(response.headers().firstValue("Cache-Control")).contains("no-store");
    }

    @Test
    void shouldLeaveSwaggerUiAndApiDocsUnchanged() throws Exception {
        HttpResponse<String> swaggerResponse = get("/swagger-ui/index.html");
        HttpResponse<String> apiDocsResponse = get("/v3/api-docs");

        assertThat(swaggerResponse.statusCode()).isEqualTo(200);
        assertThat(apiDocsResponse.statusCode()).isEqualTo(200);
        assertThat(swaggerResponse.body()).contains("Swagger UI");
        assertNoSecurityHeaders(swaggerResponse);
        assertNoSecurityHeaders(apiDocsResponse);
    }

    private HttpResponse<String> get(String path) throws Exception {
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create("http://localhost:" + port + path))
                .GET()
                .build();
        return httpClient.send(request, HttpResponse.BodyHandlers.ofString());
    }

    private void assertNoSecurityHeaders(HttpResponse<?> response) {
        assertThat(response.headers().firstValue("X-Content-Type-Options")).isEmpty();
        assertThat(response.headers().firstValue("X-Frame-Options")).isEmpty();
        assertThat(response.headers().firstValue("Content-Security-Policy")).isEmpty();
        assertThat(response.headers().firstValue("Referrer-Policy")).isEmpty();
        assertThat(response.headers().firstValue("Cache-Control")).isEmpty();
    }
}
