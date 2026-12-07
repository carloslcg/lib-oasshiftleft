package org.acme.openapi.runtime.http;

import java.time.Duration;
import java.util.Set;
import java.util.function.Predicate;

/**
 * Retry policy for HTTP requests with exponential backoff.
 *
 * <p>Defines when and how to retry failed HTTP requests, including:
 *
 * <ul>
 *   <li>Maximum retry attempts
 *   <li>Exponential backoff with jitter
 *   <li>Retryable status codes (429, 500, 502, 503, 504)
 *   <li>Custom retry conditions
 * </ul>
 *
 * <p>Example usage:
 *
 * <pre>{@code
 * RetryPolicy policy = RetryPolicy.builder()
 *     .maxAttempts(3)
 *     .initialDelay(Duration.ofSeconds(1))
 *     .maxDelay(Duration.ofSeconds(30))
 *     .backoffMultiplier(2.0)
 *     .retryOn(response -> response.statusCode() == 429 || response.isServerError())
 *     .build();
 * }</pre>
 */
public record RetryPolicy(
        int maxAttempts,
        Duration initialDelay,
        Duration maxDelay,
        double backoffMultiplier,
        boolean useJitter,
        Set<Integer> retryableStatusCodes,
        Predicate<HttpResponse> retryCondition) {

    /**
     * Default retryable status codes: 429 (Too Many Requests), 500, 502, 503, 504 (Server Errors).
     */
    public static final Set<Integer> DEFAULT_RETRYABLE_STATUS_CODES =
            Set.of(429, 500, 502, 503, 504);

    /**
     * Creates a new builder for configuring a RetryPolicy.
     *
     * @return new builder instance
     */
    public static Builder builder() {
        return new Builder();
    }

    /**
     * Creates a default retry policy with 3 attempts and exponential backoff.
     *
     * @return default RetryPolicy instance
     */
    public static RetryPolicy defaultPolicy() {
        return builder().build();
    }

    /**
     * Creates a retry policy with no retries.
     *
     * @return no-retry RetryPolicy instance
     */
    public static RetryPolicy noRetry() {
        return builder().maxAttempts(0).build();
    }

    /**
     * Checks if a response should be retried.
     *
     * @param response the HTTP response
     * @return true if the request should be retried
     */
    public boolean shouldRetry(HttpResponse response) {
        // Check custom condition first
        if (retryCondition != null && retryCondition.test(response)) {
            return true;
        }

        // Check status code
        return retryableStatusCodes.contains(response.statusCode());
    }

    /**
     * Calculates the delay before the next retry attempt.
     *
     * @param attemptNumber the attempt number (1-based)
     * @return delay duration
     */
    public Duration calculateDelay(int attemptNumber) {
        // Calculate exponential delay
        long delayMillis =
                (long) (initialDelay.toMillis() * Math.pow(backoffMultiplier, attemptNumber - 1));

        // Apply jitter if enabled (random value between 0.5x and 1.5x)
        if (useJitter) {
            double jitterFactor = 0.5 + Math.random();
            delayMillis = (long) (delayMillis * jitterFactor);
        }

        // Cap at max delay
        delayMillis = Math.min(delayMillis, maxDelay.toMillis());

        return Duration.ofMillis(delayMillis);
    }

    /** Builder for creating RetryPolicy instances with custom configuration. */
    public static class Builder {
        private int maxAttempts = 3;
        private Duration initialDelay = Duration.ofSeconds(1);
        private Duration maxDelay = Duration.ofSeconds(60);
        private double backoffMultiplier = 2.0;
        private boolean useJitter = true;
        private Set<Integer> retryableStatusCodes = DEFAULT_RETRYABLE_STATUS_CODES;
        private Predicate<HttpResponse> retryCondition;

        private Builder() {}

        /**
         * Sets the maximum number of retry attempts.
         *
         * @param maxAttempts maximum retry attempts (0 means no retries)
         * @return this builder
         */
        public Builder maxAttempts(int maxAttempts) {
            if (maxAttempts < 0) {
                throw new IllegalArgumentException("maxAttempts must be non-negative");
            }
            this.maxAttempts = maxAttempts;
            return this;
        }

        /**
         * Sets the initial delay before the first retry.
         *
         * @param delay initial delay duration
         * @return this builder
         */
        public Builder initialDelay(Duration delay) {
            this.initialDelay = delay;
            return this;
        }

        /**
         * Sets the maximum delay between retries.
         *
         * @param delay maximum delay duration
         * @return this builder
         */
        public Builder maxDelay(Duration delay) {
            this.maxDelay = delay;
            return this;
        }

        /**
         * Sets the backoff multiplier for exponential delay growth.
         *
         * @param multiplier backoff multiplier (typically 2.0)
         * @return this builder
         */
        public Builder backoffMultiplier(double multiplier) {
            if (multiplier < 1.0) {
                throw new IllegalArgumentException("backoffMultiplier must be >= 1.0");
            }
            this.backoffMultiplier = multiplier;
            return this;
        }

        /**
         * Enables or disables jitter in retry delays.
         *
         * <p>Jitter helps avoid thundering herd problems by randomizing delays.
         *
         * @param useJitter true to enable jitter
         * @return this builder
         */
        public Builder useJitter(boolean useJitter) {
            this.useJitter = useJitter;
            return this;
        }

        /**
         * Sets the HTTP status codes that should trigger retries.
         *
         * @param statusCodes set of retryable status codes
         * @return this builder
         */
        public Builder retryableStatusCodes(Set<Integer> statusCodes) {
            this.retryableStatusCodes = Set.copyOf(statusCodes);
            return this;
        }

        /**
         * Sets a custom retry condition predicate.
         *
         * <p>If provided, this condition is checked in addition to status codes.
         *
         * @param condition predicate to test if a response should be retried
         * @return this builder
         */
        public Builder retryOn(Predicate<HttpResponse> condition) {
            this.retryCondition = condition;
            return this;
        }

        /**
         * Builds the RetryPolicy.
         *
         * @return new RetryPolicy instance
         */
        public RetryPolicy build() {
            return new RetryPolicy(
                    maxAttempts,
                    initialDelay,
                    maxDelay,
                    backoffMultiplier,
                    useJitter,
                    retryableStatusCodes,
                    retryCondition);
        }
    }
}
