package org.acme.openapi.runtime;

import java.time.Instant;
import java.util.Map;
import java.util.Optional;

/**
 * Rate limit information extracted from API response headers.
 *
 * <p>Manifesto Section 10.1 specifies standard rate limit headers:
 *
 * <ul>
 *   <li><b>X-RateLimit-Limit</b>: Maximum requests allowed in the time window
 *   <li><b>X-RateLimit-Remaining</b>: Number of requests remaining in current window
 *   <li><b>X-RateLimit-Reset</b>: Unix timestamp when the rate limit resets
 *   <li><b>Retry-After</b>: Seconds to wait before retrying (on 429 responses)
 * </ul>
 *
 * <p>Example usage:
 *
 * <pre>{@code
 * UsersApi api = new UsersApi();
 * List<User> users = api.getUsers();
 *
 * RateLimitInfo rateLimit = api.getLastRateLimitInfo();
 * if (rateLimit != null) {
 *   System.out.println("Remaining: " + rateLimit.remaining());
 *   System.out.println("Resets at: " + rateLimit.resetTime());
 * }
 * }</pre>
 *
 * @param limit maximum requests allowed in time window
 * @param remaining requests remaining in current window
 * @param resetTime when the rate limit resets
 * @param retryAfter seconds to wait before retrying (from 429 responses)
 */
public record RateLimitInfo(
        Optional<Integer> limit,
        Optional<Integer> remaining,
        Optional<Instant> resetTime,
        Optional<Integer> retryAfter) {

    /**
     * Creates RateLimitInfo from HTTP response headers.
     *
     * @param headers HTTP response headers map
     * @return RateLimitInfo with extracted values, or null if no rate limit headers present
     */
    public static RateLimitInfo fromHeaders(Map<String, String> headers) {
        if (headers == null || headers.isEmpty()) {
            return null;
        }

        Optional<Integer> limit = parseIntHeader(headers, "X-RateLimit-Limit");
        Optional<Integer> remaining = parseIntHeader(headers, "X-RateLimit-Remaining");
        Optional<Instant> resetTime = parseResetTime(headers);
        Optional<Integer> retryAfter = parseIntHeader(headers, "Retry-After");

        // Only create if at least one rate limit header is present
        if (limit.isEmpty() && remaining.isEmpty() && resetTime.isEmpty() && retryAfter.isEmpty()) {
            return null;
        }

        return new RateLimitInfo(limit, remaining, resetTime, retryAfter);
    }

    /**
     * Creates RateLimitInfo with no values (for testing).
     *
     * @return empty RateLimitInfo
     */
    public static RateLimitInfo empty() {
        return new RateLimitInfo(
                Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty());
    }

    /**
     * Checks if the rate limit has been exceeded.
     *
     * @return true if remaining requests is 0
     */
    public boolean isExceeded() {
        return remaining.map(r -> r == 0).orElse(false);
    }

    /**
     * Checks if the rate limit is close to being exceeded (< 10% remaining).
     *
     * @return true if less than 10% of requests remain
     */
    public boolean isNearLimit() {
        if (limit.isEmpty() || remaining.isEmpty()) {
            return false;
        }

        int total = limit.get();
        int left = remaining.get();

        if (total == 0) {
            return false;
        }

        double percentRemaining = (double) left / total;
        return percentRemaining < 0.1;
    }

    /**
     * Gets the percentage of requests remaining.
     *
     * @return percentage (0.0 to 1.0), or empty if limit/remaining not available
     */
    public Optional<Double> percentRemaining() {
        if (limit.isEmpty() || remaining.isEmpty()) {
            return Optional.empty();
        }

        int total = limit.get();
        int left = remaining.get();

        if (total == 0) {
            return Optional.of(0.0);
        }

        return Optional.of((double) left / total);
    }

    private static Optional<Integer> parseIntHeader(
            Map<String, String> headers, String headerName) {
        String value = headers.get(headerName);
        if (value == null || value.isBlank()) {
            return Optional.empty();
        }

        try {
            return Optional.of(Integer.parseInt(value.trim()));
        } catch (NumberFormatException e) {
            return Optional.empty();
        }
    }

    private static Optional<Instant> parseResetTime(Map<String, String> headers) {
        String value = headers.get("X-RateLimit-Reset");
        if (value == null || value.isBlank()) {
            return Optional.empty();
        }

        try {
            long epochSeconds = Long.parseLong(value.trim());
            return Optional.of(Instant.ofEpochSecond(epochSeconds));
        } catch (NumberFormatException e) {
            return Optional.empty();
        }
    }
}
