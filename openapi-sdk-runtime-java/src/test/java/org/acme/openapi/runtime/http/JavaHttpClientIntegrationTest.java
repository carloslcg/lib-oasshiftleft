package org.acme.openapi.runtime.http;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Map;
import okhttp3.mockwebserver.MockResponse;
import okhttp3.mockwebserver.MockWebServer;
import okhttp3.mockwebserver.RecordedRequest;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class JavaHttpClientIntegrationTest {

    private MockWebServer server;
    private JavaHttpClient client;

    @BeforeEach
    void setUp() throws Exception {
        server = new MockWebServer();
        server.start();
        client = JavaHttpClient.create();
    }

    @AfterEach
    void tearDown() throws Exception {
        server.shutdown();
    }

    @Test
    void shouldExecuteGetRequest() throws Exception {
        server.enqueue(new MockResponse().setResponseCode(200).setBody("java-hello"));

        HttpRequest request = HttpRequest.builder("GET", server.url("/java").uri()).build();
        HttpResponse response = client.execute(request);

        assertThat(response.statusCode()).isEqualTo(200);
        assertThat(new String(response.body().get())).isEqualTo("java-hello");
    }

    @Test
    void shouldExecutePostWithBodyAndHeaders() throws Exception {
        server.enqueue(new MockResponse().setResponseCode(200));

        HttpRequest request =
                HttpRequest.builder("POST", server.url("/post").uri())
                        .headers(Map.of("X-Test", List.of("value")))
                        .body("java-payload".getBytes())
                        .contentType("application/json")
                        .build();

        HttpResponse response = client.execute(request);
        assertThat(response.statusCode()).isEqualTo(200);

        RecordedRequest recorded = server.takeRequest();
        assertThat(recorded.getMethod()).isEqualTo("POST");
        assertThat(recorded.getHeader("X-Test")).isEqualTo("value");
        assertThat(recorded.getHeader("Content-Type")).isEqualTo("application/json");
        assertThat(recorded.getBody().readUtf8()).isEqualTo("java-payload");
    }
}
