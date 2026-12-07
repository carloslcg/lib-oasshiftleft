package org.acme.openapi.runtime;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Map;
import org.junit.jupiter.api.Test;

class RateLimitParsingTest {

    @Test
    void shouldParseHeaders() {
        Map<String, String> headers =
                Map.of(
                        "X-RateLimit-Limit", "100",
                        "X-RateLimit-Remaining", "50",
                        "X-RateLimit-Reset", "1700000000",
                        "Retry-After", "10");

        RateLimitInfo info = RateLimitInfo.fromHeaders(headers);
        assertThat(info).isNotNull();
        assertThat(info.limit()).contains(100);
        assertThat(info.remaining()).contains(50);
        assertThat(info.retryAfter()).contains(10);
    }

    @Test
    void shouldHandleMalformedHeaders() {
        Map<String, String> headers =
                Map.of(
                        "X-RateLimit-Limit", "abc",
                        "X-RateLimit-Reset", "not-a-number");

        RateLimitInfo info = RateLimitInfo.fromHeaders(headers);
        assertThat(info).isNull();
    }

    @Test
    void shouldHandleEmptyValues() {
        Map<String, String> headers =
                Map.of(
                        "X-RateLimit-Limit", "",
                        "Retry-After", "  ");

        RateLimitInfo info = RateLimitInfo.fromHeaders(headers);
        assertThat(info).isNull();
    }
}
