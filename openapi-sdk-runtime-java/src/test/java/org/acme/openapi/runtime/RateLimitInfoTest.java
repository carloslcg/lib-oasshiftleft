package org.acme.openapi.runtime;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import java.util.Map;
import org.junit.jupiter.api.Test;

class RateLimitInfoTest {

    @Test
    void shouldParseFromHeaders() {
        Map<String, String> headers =
                Map.of(
                        "X-RateLimit-Limit", "100",
                        "X-RateLimit-Remaining", "50",
                        "X-RateLimit-Reset", "1700000000");

        RateLimitInfo info = RateLimitInfo.fromHeaders(headers);

        assertThat(info).isNotNull();
        assertThat(info.limit()).isPresent().contains(100);
        assertThat(info.remaining()).isPresent().contains(50);
        assertThat(info.resetTime()).isPresent().contains(Instant.ofEpochSecond(1700000000));
        assertThat(info.isExceeded()).isFalse();
        assertThat(info.isNearLimit()).isFalse();
        assertThat(info.percentRemaining()).isPresent().contains(0.5);
    }

    @Test
    void shouldHandleMissingHeaders() {
        assertThat(RateLimitInfo.fromHeaders(Map.of())).isNull();
        assertThat(RateLimitInfo.fromHeaders(null)).isNull();
    }

    @Test
    void shouldDetectExceededLimit() {
        RateLimitInfo info =
                RateLimitInfo.fromHeaders(
                        Map.of(
                                "X-RateLimit-Limit", "100",
                                "X-RateLimit-Remaining", "0"));

        assertThat(info.isExceeded()).isTrue();
        assertThat(info.isNearLimit()).isTrue();
    }

    @Test
    void shouldDetectNearLimit() {
        RateLimitInfo info =
                RateLimitInfo.fromHeaders(
                        Map.of(
                                "X-RateLimit-Limit", "100",
                                "X-RateLimit-Remaining", "5"));

        assertThat(info.isNearLimit()).isTrue();
        assertThat(info.isExceeded()).isFalse();
    }

    @Test
    void shouldHandleZeroLimit() {
        RateLimitInfo info =
                new RateLimitInfo(
                        java.util.Optional.of(0),
                        java.util.Optional.of(0),
                        java.util.Optional.empty(),
                        java.util.Optional.empty());
        assertThat(info.isNearLimit()).isFalse();
        assertThat(info.percentRemaining()).isPresent().contains(0.0);
    }

    @Test
    void shouldTestRecordMethods() {
        RateLimitInfo info1 = RateLimitInfo.empty();
        RateLimitInfo info2 = RateLimitInfo.empty();
        assertThat(info1).isEqualTo(info2);
        assertThat(info1.hashCode()).isEqualTo(info2.hashCode());
        assertThat(info1.toString()).contains("RateLimitInfo");
    }
}
