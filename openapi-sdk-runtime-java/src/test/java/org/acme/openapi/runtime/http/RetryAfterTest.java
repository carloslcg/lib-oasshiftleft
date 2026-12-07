package org.acme.openapi.runtime.http;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.net.URI;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class RetryAfterTest {

    @Test
    void shouldRespectRetryAfterSeconds() throws Exception {
        MockHttpClient mock = new MockHttpClient();
        mock.responses.add(HttpResponse.withoutBody(429, Map.of("Retry-After", List.of("1"))));
        mock.responses.add(HttpResponse.withoutBody(200, Map.of()));

        RetryPolicy policy =
                RetryPolicy.builder().maxAttempts(2).initialDelay(Duration.ofMillis(100)).build();

        RetryableHttpClient client = new RetryableHttpClient(mock, policy);
        HttpRequest request = HttpRequest.builder("GET", URI.create("http://test")).build();

        long start = System.currentTimeMillis();
        HttpResponse response = client.execute(request);
        long duration = System.currentTimeMillis() - start;

        assertThat(response.statusCode()).isEqualTo(200);
        assertThat(duration).isGreaterThanOrEqualTo(1000); // 1 second from header
    }

    @Test
    void shouldRespectRetryAfterDate() throws Exception {
        MockHttpClient mock = new MockHttpClient();

        // Set reset time 2 seconds in the future
        java.time.ZonedDateTime resetTime =
                java.time.ZonedDateTime.now(java.time.ZoneOffset.UTC).plusSeconds(2);
        String dateStr = java.time.format.DateTimeFormatter.RFC_1123_DATE_TIME.format(resetTime);

        mock.responses.add(HttpResponse.withoutBody(429, Map.of("Retry-After", List.of(dateStr))));
        mock.responses.add(HttpResponse.withoutBody(200, Map.of()));

        RetryPolicy policy =
                RetryPolicy.builder().maxAttempts(2).initialDelay(Duration.ofMillis(100)).build();

        RetryableHttpClient client = new RetryableHttpClient(mock, policy);
        HttpRequest request = HttpRequest.builder("GET", URI.create("http://test")).build();

        long start = System.currentTimeMillis();
        HttpResponse response = client.execute(request);
        long duration = System.currentTimeMillis() - start;

        assertThat(response.statusCode()).isEqualTo(200);
        assertThat(duration).isGreaterThanOrEqualTo(900); // Wait approx 1 second
    }

    @Test
    void shouldHandleInvalidRetryAfter() throws Exception {
        MockHttpClient mock = new MockHttpClient();
        mock.responses.add(
                HttpResponse.withoutBody(429, Map.of("Retry-After", List.of("invalid"))));
        mock.responses.add(HttpResponse.withoutBody(200, Map.of()));

        RetryPolicy policy =
                RetryPolicy.builder().maxAttempts(2).initialDelay(Duration.ofMillis(10)).build();

        RetryableHttpClient client = new RetryableHttpClient(mock, policy);
        client.execute(HttpRequest.builder("GET", URI.create("http://test")).build());

        assertThat(mock.callCount).isEqualTo(2); // Should still retry using policy
    }

    @Test
    void shouldHandleEmptyRetryAfter() throws Exception {
        MockHttpClient mock = new MockHttpClient();
        mock.responses.add(HttpResponse.withoutBody(429, Map.of("Retry-After", List.of(""))));
        mock.responses.add(HttpResponse.withoutBody(200, Map.of()));

        RetryPolicy policy =
                RetryPolicy.builder().maxAttempts(2).initialDelay(Duration.ofMillis(10)).build();

        RetryableHttpClient client = new RetryableHttpClient(mock, policy);
        client.execute(HttpRequest.builder("GET", URI.create("http://test")).build());

        assertThat(mock.callCount).isEqualTo(2);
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
