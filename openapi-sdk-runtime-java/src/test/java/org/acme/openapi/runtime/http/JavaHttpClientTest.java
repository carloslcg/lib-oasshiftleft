package org.acme.openapi.runtime.http;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;
import org.junit.jupiter.api.Test;

class JavaHttpClientTest {

    @Test
    void shouldBuildClient() {
        JavaHttpClient client =
                JavaHttpClient.builder()
                        .connectTimeout(Duration.ofSeconds(5))
                        .requestTimeout(Duration.ofSeconds(10))
                        .httpVersion(java.net.http.HttpClient.Version.HTTP_1_1)
                        .redirectPolicy(java.net.http.HttpClient.Redirect.ALWAYS)
                        .addRequestInterceptor(r -> r)
                        .addResponseInterceptor(r -> r)
                        .build();

        assertThat(client).isNotNull();
        assertThat(client.getRequestInterceptors()).hasSize(1);
        assertThat(client.getResponseInterceptors()).hasSize(1);
    }

    @Test
    void shouldHandleInterceptors() {
        JavaHttpClient client = JavaHttpClient.create();
        RequestInterceptor reqInt = request -> request;
        ResponseInterceptor resInt = response -> response;

        client.addRequestInterceptor(reqInt);
        client.addResponseInterceptor(resInt);

        assertThat(client.getRequestInterceptors()).contains(reqInt);
        assertThat(client.getResponseInterceptors()).contains(resInt);
    }

    @Test
    void shouldClose() {
        JavaHttpClient client = JavaHttpClient.create();
        client.close(); // Should not throw
    }
}
