package org.acme.openapi.runtime.http;

import static org.assertj.core.api.Assertions.assertThat;

import java.net.URI;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class HttpModelTest {

    @Test
    void shouldBuildRequest() {
        HttpRequest request =
                HttpRequest.builder("POST", URI.create("https://api.example.com/data"))
                        .headers(Map.of("Content-Type", List.of("application/json")))
                        .body("{\"key\":\"value\"}".getBytes())
                        .contentType("application/json")
                        .build();

        assertThat(request.method()).isEqualTo("POST");
        assertThat(request.uri().toString()).isEqualTo("https://api.example.com/data");
        assertThat(request.headers()).containsEntry("Content-Type", List.of("application/json"));
        assertThat(request.body()).isPresent();
        assertThat(new String(request.body().get())).isEqualTo("{\"key\":\"value\"}");
    }

    @Test
    void shouldBuildResponse() {
        HttpResponse response =
                HttpResponse.of(
                        200,
                        Map.of("Content-Type", List.of("application/json")),
                        "{\"id\":1}".getBytes());

        assertThat(response.statusCode()).isEqualTo(200);
        assertThat(response.headers()).containsEntry("Content-Type", List.of("application/json"));
        assertThat(response.body()).isPresent();
        assertThat(new String(response.body().get())).isEqualTo("{\"id\":1}");
        assertThat(response.isSuccessful()).isTrue();
    }

    @Test
    void shouldIdentifyErrorResponse() {
        HttpResponse response = HttpResponse.withoutBody(404, Map.of());

        assertThat(response.isSuccessful()).isFalse();
        assertThat(response.isClientError()).isTrue();
        assertThat(response.isServerError()).isFalse();
        assertThat(response.statusCode()).isEqualTo(404);

        HttpResponse serverError = HttpResponse.withoutBody(503, Map.of());
        assertThat(serverError.isSuccessful()).isFalse();
        assertThat(serverError.isClientError()).isFalse();
        assertThat(serverError.isServerError()).isTrue();
    }

    @Test
    void shouldGetHeaders() {
        HttpResponse response =
                HttpResponse.withoutBody(
                        200,
                        Map.of(
                                "Content-Type", List.of("text/plain", "application/json"),
                                "Empty", List.of()));

        assertThat(response.getHeader("content-type")).isPresent().contains("text/plain");
        assertThat(response.getHeaders("content-type"))
                .containsExactly("text/plain", "application/json");

        assertThat(response.getHeader("missing")).isEmpty();
        assertThat(response.getHeaders("missing")).isEmpty();

        assertThat(response.getHeader("Empty")).isEmpty();
    }
}
