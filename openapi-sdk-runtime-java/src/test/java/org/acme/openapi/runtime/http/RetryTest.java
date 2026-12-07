package org.acme.openapi.runtime.http;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.net.URI;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class RetryTest {

    @Test
    void shouldCalculateBackoff() {
        RetryPolicy policy =
                RetryPolicy.builder()
                        .initialDelay(Duration.ofMillis(100))
                        .maxDelay(Duration.ofMillis(500))
                        .backoffMultiplier(2.0)
                        .useJitter(false)
                        .build();

        assertThat(policy.calculateDelay(1).toMillis()).isEqualTo(100);
        assertThat(policy.calculateDelay(2).toMillis()).isEqualTo(200);
        assertThat(policy.calculateDelay(3).toMillis()).isEqualTo(400);
        assertThat(policy.calculateDelay(4).toMillis()).isEqualTo(500); // Capped at max
    }

    @Test
    void shouldApplyJitter() {
        RetryPolicy policy =
                RetryPolicy.builder().initialDelay(Duration.ofMillis(100)).useJitter(true).build();

        // Jitter makes it unpredictable, but we can check it stays within bounds
        for (int i = 0; i < 10; i++) {
            long delay = policy.calculateDelay(1).toMillis();
            assertThat(delay).isBetween(0L, 200L); // Default multiplier is 2.0
        }
    }

    @Test
    void shouldRetryOnStatus() {
        RetryPolicy policy = RetryPolicy.defaultPolicy();

        assertThat(policy.shouldRetry(HttpResponse.withoutBody(500, Map.of()))).isTrue();
        assertThat(policy.shouldRetry(HttpResponse.withoutBody(200, Map.of()))).isFalse();
    }

    @Test
    void shouldExecuteWithRetry() throws Exception {
        MockHttpClient mock = new MockHttpClient();
        mock.responses.add(HttpResponse.withoutBody(500, Map.of()));
        mock.responses.add(HttpResponse.withoutBody(200, Map.of()));

        RetryPolicy policy =
                RetryPolicy.builder()
                        .maxAttempts(2)
                        .initialDelay(Duration.ofMillis(1))
                        .useJitter(false)
                        .build();

        RetryableHttpClient client = new RetryableHttpClient(mock, policy);
        HttpRequest request = HttpRequest.builder("GET", URI.create("http://test")).build();

        HttpResponse response = client.execute(request);

        assertThat(response.statusCode()).isEqualTo(200);
        assertThat(mock.callCount).isEqualTo(2);
    }

    @Test
    void shouldFailAfterExhaustingRetries() throws Exception {
        MockHttpClient mock = new MockHttpClient();
        mock.responses.add(HttpResponse.withoutBody(500, Map.of()));
        mock.responses.add(HttpResponse.withoutBody(500, Map.of()));

        RetryPolicy policy =
                RetryPolicy.builder().maxAttempts(1).initialDelay(Duration.ofMillis(1)).build();

        RetryableHttpClient client = new RetryableHttpClient(mock, policy);
        HttpRequest request = HttpRequest.builder("GET", URI.create("http://test")).build();

        HttpResponse response = client.execute(request);
        assertThat(response.statusCode()).isEqualTo(500);
        assertThat(mock.callCount).isEqualTo(2); // 1 initial + 1 retry
    }

    private static class MockHttpClient implements HttpClient {
        int callCount = 0;
        List<HttpResponse> responses = new ArrayList<>();

        @Override
        public HttpResponse execute(HttpRequest request) throws IOException {
            callCount++;
            if (responses.isEmpty()) return HttpResponse.withoutBody(200, Map.of());
            return responses.remove(0);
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
