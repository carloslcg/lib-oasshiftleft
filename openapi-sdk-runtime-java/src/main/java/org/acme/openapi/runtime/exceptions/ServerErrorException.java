package org.acme.openapi.runtime.exceptions;

import java.time.Duration;
import java.util.Optional;

/**
 * Exception for 5xx server errors (500, 503, etc.).
 *
 * <p>Thrown when the API server encounters an error. For 503 Service Unavailable responses,
 * includes Retry-After information (Manifesto Section 3.4).
 *
 * <p>Example usage:
 *
 * <pre>{@code
 * try {
 *   User user = usersApi.createUser(newUser);
 * } catch (ServerErrorException e) {
 *   System.err.println("Server error: " + e.getDetail());
 *
 *   if (e.getStatusCode() == 503 && e.getRetryAfter().isPresent()) {
 *     Duration waitTime = e.getRetryAfter().get();
 *     System.err.println("Service unavailable. Retry after " + waitTime.getSeconds() + "s");
 *   }
 * }
 * }</pre>
 */
public class ServerErrorException extends ApiException {

    private final Optional<Integer> retryAfterSeconds;

    /**
     * Creates a server error exception.
     *
     * @param error the API error details
     * @param retryAfterSeconds Retry-After value from response headers
     */
    public ServerErrorException(ApiError error, Integer retryAfterSeconds) {
        super(error);
        this.retryAfterSeconds = Optional.ofNullable(retryAfterSeconds);
    }

    /**
     * Creates a server error exception with cause.
     *
     * @param error the API error details
     * @param retryAfterSeconds Retry-After value
     * @param cause the underlying cause
     */
    public ServerErrorException(ApiError error, Integer retryAfterSeconds, Throwable cause) {
        super(error, cause);
        this.retryAfterSeconds = Optional.ofNullable(retryAfterSeconds);
    }

    /**
     * Creates a server error exception from basic information.
     *
     * @param status HTTP status code (500, 503, etc.)
     * @param title error title
     * @param detail error detail
     */
    public ServerErrorException(int status, String title, String detail) {
        super(status, title, detail);
        this.retryAfterSeconds = Optional.empty();
    }

    /**
     * Gets the Retry-After duration from response headers.
     *
     * <p>Applicable for 503 Service Unavailable responses (Manifesto Section 3.4).
     *
     * @return retry duration if Retry-After header was present
     */
    public Optional<Duration> getRetryAfter() {
        return retryAfterSeconds.map(Duration::ofSeconds);
    }

    /**
     * Checks if this is a service unavailable (503) error.
     *
     * @return true if status code is 503
     */
    public boolean isServiceUnavailable() {
        return getStatusCode() == 503;
    }

    /**
     * Checks if this error has retry timing information.
     *
     * @return true if Retry-After header was present
     */
    public boolean hasRetryTiming() {
        return retryAfterSeconds.isPresent();
    }
}
