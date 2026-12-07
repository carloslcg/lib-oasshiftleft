package org.acme.openapi.runtime.exceptions;

import java.time.Duration;
import java.time.Instant;
import java.util.Optional;
import org.acme.openapi.runtime.RateLimitInfo;

/**
 * Exception for 429 Too Many Requests rate limit errors.
 *
 * <p>Thrown when the client has exceeded the API rate limit. Includes rate limit information and
 * retry timing from response headers (Manifesto Section 10.1 and 3.4).
 *
 * <p>Example usage:
 *
 * <pre>{@code
 * try {
 *   List<User> users = usersApi.getUsers();
 * } catch (RateLimitExceededException e) {
 *   System.err.println("Rate limit exceeded: " + e.getDetail());
 *
 *   // Get retry timing
 *   if (e.getRetryAfter().isPresent()) {
 *     Duration waitTime = e.getRetryAfter().get();
 *     System.err.println("Retry after " + waitTime.getSeconds() + " seconds");
 *   }
 *
 *   // Get rate limit info
 *   RateLimitInfo rateLimitInfo = e.getRateLimitInfo();
 *   rateLimitInfo.remaining().ifPresent(r ->
 *     System.err.println("Remaining requests: " + r)
 *   );
 * }
 * }</pre>
 */
public class RateLimitExceededException extends ApiException {

    private final RateLimitInfo rateLimitInfo;

    /**
     * Creates a rate limit exception.
     *
     * @param error the API error details
     * @param rateLimitInfo rate limit information from response headers
     */
    public RateLimitExceededException(ApiError error, RateLimitInfo rateLimitInfo) {
        super(error);
        this.rateLimitInfo = rateLimitInfo;
    }

    /**
     * Creates a rate limit exception with cause.
     *
     * @param error the API error details
     * @param rateLimitInfo rate limit information
     * @param cause the underlying cause
     */
    public RateLimitExceededException(
            ApiError error, RateLimitInfo rateLimitInfo, Throwable cause) {
        super(error, cause);
        this.rateLimitInfo = rateLimitInfo;
    }

    /**
     * Creates a rate limit exception from basic information.
     *
     * @param title error title
     * @param detail error detail
     * @param rateLimitInfo rate limit information
     */
    public RateLimitExceededException(String title, String detail, RateLimitInfo rateLimitInfo) {
        super(429, title, detail);
        this.rateLimitInfo = rateLimitInfo;
    }

    /**
     * Gets rate limit information from response headers.
     *
     * @return rate limit info
     */
    public RateLimitInfo getRateLimitInfo() {
        return rateLimitInfo;
    }

    /**
     * Gets the Retry-After duration from response headers.
     *
     * <p>Indicates how long to wait before retrying the request (Manifesto Section 3.4).
     *
     * @return retry duration if Retry-After header was present
     */
    public Optional<Duration> getRetryAfter() {
        if (rateLimitInfo == null) {
            return Optional.empty();
        }

        return rateLimitInfo.retryAfter().map(seconds -> Duration.ofSeconds(seconds));
    }

    /**
     * Gets the time when the rate limit resets.
     *
     * @return reset time if X-RateLimit-Reset header was present
     */
    public Optional<Instant> getResetTime() {
        if (rateLimitInfo == null) {
            return Optional.empty();
        }

        return rateLimitInfo.resetTime();
    }

    /**
     * Calculates how long to wait before retrying.
     *
     * <p>Uses Retry-After header if available, otherwise calculates from reset time.
     *
     * @return duration to wait before retry
     */
    public Optional<Duration> calculateWaitTime() {
        // Prefer Retry-After header
        Optional<Duration> retryAfter = getRetryAfter();
        if (retryAfter.isPresent()) {
            return retryAfter;
        }

        // Calculate from reset time
        return getResetTime()
                .map(resetTime -> Duration.between(Instant.now(), resetTime))
                .filter(duration -> duration.isPositive());
    }
}
