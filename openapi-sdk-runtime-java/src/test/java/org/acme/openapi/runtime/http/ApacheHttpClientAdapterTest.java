package org.acme.openapi.runtime.http;

import static org.assertj.core.api.Assertions.assertThat;

import okhttp3.mockwebserver.MockResponse;
import okhttp3.mockwebserver.MockWebServer;
import okhttp3.mockwebserver.RecordedRequest;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class ApacheHttpClientAdapterTest {

    private MockWebServer server;
    private HttpClient client;

    @BeforeEach
    void setUp() throws Exception {
        server = new MockWebServer();
        server.start();
        ApacheHttpClientProvider provider = new ApacheHttpClientProvider();
        client = provider.create();
    }

    @AfterEach
    void tearDown() throws Exception {
        server.shutdown();
    }

    @Test
    void shouldExecuteGetRequest() throws Exception {
        server.enqueue(new MockResponse().setResponseCode(200).setBody("apache-hello"));

        HttpRequest request = HttpRequest.builder("GET", server.url("/apache").uri()).build();
        HttpResponse response = client.execute(request);

        assertThat(response.statusCode()).isEqualTo(200);
        assertThat(new String(response.body().get())).isEqualTo("apache-hello");
    }

    @Test
    void shouldExecutePostWithBody() throws Exception {
        server.enqueue(new MockResponse().setResponseCode(200));

        HttpRequest request =
                HttpRequest.builder("POST", server.url("/post").uri())
                        .body("apache-payload".getBytes())
                        .contentType("application/json")
                        .build();

        HttpResponse response = client.execute(request);
        assertThat(response.statusCode()).isEqualTo(200);

        RecordedRequest recorded = server.takeRequest();
        assertThat(recorded.getBody().readUtf8()).isEqualTo("apache-payload");
    }
}
