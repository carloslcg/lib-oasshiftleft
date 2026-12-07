package org.acme.openapi.runtime;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.IOException;
import java.util.List;
import java.util.Map;
import org.acme.openapi.runtime.http.*;
import org.junit.jupiter.api.Test;

class ApiClientTest {

    @Test
    void shouldBuildClient() {
        ObjectMapper mapper = new ObjectMapper();
        ApiClient client =
                ApiClient.builder()
                        .baseUrl("https://api.example.com")
                        .objectMapper(mapper)
                        .addDefaultHeader("X-Test", "value")
                        .build();

        assertThat(client.getBaseUrl()).isEqualTo("https://api.example.com/");
        assertThat(client.getObjectMapper()).isSameAs(mapper);
        assertThat(client.getDefaultHeaders()).containsEntry("X-Test", "value");
    }

    @Test
    void shouldExecuteRequest() throws Exception {
        MockHttpClient mock = new MockHttpClient();
        ApiClient client = ApiClient.builder().baseUrl("http://localhost").httpClient(mock).build();

        HttpResponse response =
                client.execute(
                        "GET",
                        "/test",
                        Map.of("q", List.of("v")),
                        Map.of("X-Header", List.of("h")),
                        null,
                        null);

        assertThat(response).isNotNull();
        assertThat(mock.lastRequest.uri().toString()).contains("q=v");
        assertThat(mock.lastRequest.headers()).containsEntry("X-Header", List.of("h"));
    }

    @Test
    void shouldSerializeAndDeserialize() throws Exception {
        ApiClient client = ApiClient.create("http://localhost");
        TestModel user = new TestModel("alice");

        byte[] bytes = client.serialize(user);
        TestModel deserialized = client.deserialize(bytes, TestModel.class);

        assertThat(deserialized.name()).isEqualTo("alice");
    }

    @Test
    void shouldManageDefaultHeaders() {
        ApiClient client = ApiClient.create("http://localhost");
        client.setDefaultHeader("X-Custom", "val");

        assertThat(client.getDefaultHeaders()).containsEntry("X-Custom", "val");

        client.removeDefaultHeader("X-Custom");
        assertThat(client.getDefaultHeaders()).doesNotContainKey("X-Custom");
    }

    private record TestModel(String name) {}

    private static class MockHttpClient implements HttpClient {
        HttpRequest lastRequest;

        @Override
        public HttpResponse execute(HttpRequest request) throws IOException {
            this.lastRequest = request;
            return HttpResponse.withoutBody(200, Map.of());
        }

        @Override
        public void addRequestInterceptor(RequestInterceptor i) {}

        @Override
        public void addResponseInterceptor(ResponseInterceptor i) {}

        @Override
        public List<RequestInterceptor> getRequestInterceptors() {
            return List.of();
        }

        @Override
        public List<ResponseInterceptor> getResponseInterceptors() {
            return List.of();
        }

        @Override
        public void close() {}
    }
}
