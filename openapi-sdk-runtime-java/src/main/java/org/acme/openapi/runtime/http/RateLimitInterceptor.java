package org.acme.openapi.runtime.http;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.function.Consumer;
import org.acme.openapi.runtime.RateLimitInfo;

/**
 * Response interceptor for extracting and monitoring rate limit information.
 *
 * <p>Extracts rate limit information from HTTP response headers per Manifesto Section 10.1:
 *
 * <ul>
 *   <li><b>X-RateLimit-Limit</b>: Maximum requests allowed in time window
 *   <li><b>X-RateLimit-Remaining</b>: Number of requests remaining in current window
 *   <li><b>X-RateLimit-Reset</b>: Unix timestamp when the rate limit resets
 *   <li><b>Retry-After</b>: Seconds to wait before retrying (on 429 responses)
 * </ul>
 *
 * <p>Example usage:
 *
 * <pre>{@code
 * RateLimitInterceptor rateLimitInterceptor = RateLimitInterceptor.builder()
 *     .onRateLimitInfo(info -> {
 *         if (info.isNearLimit()) {
 *             logger.warn("Rate limit nearly exceeded: {}% remaining",
 *                 info.percentRemaining().orElse(0.0) * 100);
 *         }
 *     })
 *     .onRateLimitExceeded(info -> {
 *         logger.error("Rate limit exceeded! Reset at: {}", info.resetTime());
 *     })
 *     .build();
 *
 * httpClient.addResponseInterceptor(rateLimitInterceptor);
 * }</pre>
 */
public class RateLimitInterceptor implements ResponseInterceptor {

    private final Consumer<RateLimitInfo> onRateLimitInfo;
    private final Consumer<RateLimitInfo> onRateLimitExceeded;
    private volatile RateLimitInfo lastRateLimitInfo;

    private RateLimitInterceptor(Builder builder) {
        this.onRateLimitInfo = builder.onRateLimitInfo;
        this.onRateLimitExceeded = builder.onRateLimitExceeded;
    }

    /**
     * Creates a new builder for configuring a RateLimitInterceptor.
     *
     * @return new builder instance
     */
    public static Builder builder() {
        return new Builder();
    }

    /**
     * Creates a RateLimitInterceptor with no callbacks.
     *
     * @return new RateLimitInterceptor instance
     */
    public static RateLimitInterceptor create() {
        return builder().build();
    }

    @Override
    public HttpResponse intercept(HttpResponse response) {
        // Convert multi-value headers to single-value map for RateLimitInfo
        Map<String, String> singleValueHeaders = new HashMap<>();
        response.headers()
                .forEach(
                        (name, values) -> {
                            if (!values.isEmpty()) {
                                singleValueHeaders.put(name, values.get(0));
                            }
                        });

        // Extract rate limit information
        RateLimitInfo rateLimitInfo = RateLimitInfo.fromHeaders(singleValueHeaders);

        if (rateLimitInfo != null) {
            lastRateLimitInfo = rateLimitInfo;

            // Notify callback if provided
            if (onRateLimitInfo != null) {
                onRateLimitInfo.accept(rateLimitInfo);
            }

            // Check if rate limit exceeded
            if (rateLimitInfo.isExceeded() && onRateLimitExceeded != null) {
                onRateLimitExceeded.accept(rateLimitInfo);
            }
        }

        return response;
    }

    /**
     * Gets the rate limit information from the last response.
     *
     * @return rate limit information, or empty if no rate limit headers were present
     */
    public Optional<RateLimitInfo> getLastRateLimitInfo() {
        return Optional.ofNullable(lastRateLimitInfo);
    }

    /** Builder for creating RateLimitInterceptor instances with custom callbacks. */
    public static class Builder {
        private Consumer<RateLimitInfo> onRateLimitInfo;
        private Consumer<RateLimitInfo> onRateLimitExceeded;

        private Builder() {}

        /**
         * Sets a callback for rate limit information extraction.
         *
         * <p>Called every time rate limit headers are present in a response.
         *
         * @param callback callback to invoke with rate limit information
         * @return this builder
         */
        public Builder onRateLimitInfo(Consumer<RateLimitInfo> callback) {
            this.onRateLimitInfo = callback;
            return this;
        }

        /**
         * Sets a callback for rate limit exceeded events.
         *
         * <p>Called when remaining requests is 0 (typically with 429 responses).
         *
         * @param callback callback to invoke when rate limit is exceeded
         * @return this builder
         */
        public Builder onRateLimitExceeded(Consumer<RateLimitInfo> callback) {
            this.onRateLimitExceeded = callback;
            return this;
        }

        /**
         * Builds the RateLimitInterceptor.
         *
         * @return new RateLimitInterceptor instance
         */
        public RateLimitInterceptor build() {
            return new RateLimitInterceptor(this);
        }
    }
}
