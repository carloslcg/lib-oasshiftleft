package org.acme.openapi.runtime.exceptions;

import static org.assertj.core.api.Assertions.assertThat;

import org.acme.openapi.runtime.RateLimitInfo;
import org.junit.jupiter.api.Test;

class RateLimitExceededExceptionTest {

    @Test
    void shouldExtractRateLimitInfo() {
        RateLimitInfo info =
                new RateLimitInfo(
                        java.util.Optional.empty(),
                        java.util.Optional.empty(),
                        java.util.Optional.of(java.time.Instant.now().plusSeconds(60)),
                        java.util.Optional.of(30));

        RateLimitExceededException ex = new RateLimitExceededException("Title", "Detail", info);

        assertThat(ex.getRateLimitInfo()).isSameAs(info);
        assertThat(ex.getStatusCode()).isEqualTo(429);
        assertThat(ex.getRetryAfter()).isPresent().contains(java.time.Duration.ofSeconds(30));
        assertThat(ex.getResetTime()).isPresent();
        assertThat(ex.calculateWaitTime()).isPresent().contains(java.time.Duration.ofSeconds(30));
    }

    @Test
    void shouldCalculateWaitTimeFromReset() {
        java.time.Instant reset = java.time.Instant.now().plusSeconds(10);
        RateLimitInfo info =
                new RateLimitInfo(
                        java.util.Optional.empty(),
                        java.util.Optional.of(5),
                        java.util.Optional.of(reset),
                        java.util.Optional.empty());

        RateLimitExceededException ex = new RateLimitExceededException("Title", "Detail", info);

        assertThat(ex.getRetryAfter()).isEmpty();
        assertThat(ex.calculateWaitTime()).isPresent();
        assertThat(ex.calculateWaitTime().get().getSeconds()).isLessThanOrEqualTo(10);
    }

    @Test
    void shouldHandleNullInfo() {
        RateLimitExceededException ex = new RateLimitExceededException("Title", "Detail", null);
        assertThat(ex.getRetryAfter()).isEmpty();
        assertThat(ex.getResetTime()).isEmpty();
        assertThat(ex.calculateWaitTime()).isEmpty();
    }
}
