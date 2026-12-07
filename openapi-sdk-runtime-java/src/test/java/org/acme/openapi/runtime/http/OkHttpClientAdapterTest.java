package org.acme.openapi.runtime.http;

import static org.assertj.core.api.Assertions.assertThat;

import okhttp3.mockwebserver.MockResponse;
import okhttp3.mockwebserver.MockWebServer;
import okhttp3.mockwebserver.RecordedRequest;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class OkHttpClientAdapterTest {

    private MockWebServer server;
    private HttpClient client;

    @BeforeEach
    void setUp() throws Exception {
        server = new MockWebServer();
        server.start();
        OkHttpClientProvider provider = new OkHttpClientProvider();
        client = provider.create();
    }

    @AfterEach
    void tearDown() throws Exception {
        server.shutdown();
    }

    @Test
    void shouldExecuteGetRequest() throws Exception {
        server.enqueue(new MockResponse().setResponseCode(200).setBody("hello"));

        HttpRequest request = HttpRequest.builder("GET", server.url("/test").uri()).build();
        HttpResponse response = client.execute(request);

        assertThat(response.statusCode()).isEqualTo(200);
        assertThat(new String(response.body().get())).isEqualTo("hello");

        RecordedRequest recorded = server.takeRequest();
        assertThat(recorded.getMethod()).isEqualTo("GET");
        assertThat(recorded.getPath()).isEqualTo("/test");
    }

    @Test
    void shouldExecutePostWithBody() throws Exception {
        server.enqueue(new MockResponse().setResponseCode(201));

        HttpRequest request =
                HttpRequest.builder("POST", server.url("/data").uri())
                        .body("payload".getBytes())
                        .contentType("text/plain")
                        .build();

        HttpResponse response = client.execute(request);
        assertThat(response.statusCode()).isEqualTo(201);

        RecordedRequest recorded = server.takeRequest();
        assertThat(recorded.getMethod()).isEqualTo("POST");
        assertThat(recorded.getBody().readUtf8()).isEqualTo("payload");
        assertThat(recorded.getHeader("Content-Type")).isEqualTo("text/plain");
    }
}
