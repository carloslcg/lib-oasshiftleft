package org.acme.openapi.runtime.http;

import java.io.IOException;
import java.util.List;
import java.util.concurrent.TimeUnit;

/**
 * HTTP client decorator that adds retry logic with exponential backoff.
 *
 * <p>Wraps an existing HttpClient and automatically retries failed requests according to the
 * configured RetryPolicy.
 *
 * <p>Features:
 *
 * <ul>
 *   <li>Configurable retry attempts and delays
 *   <li>Exponential backoff with optional jitter
 *   <li>Respect Retry-After header from 429/503 responses
 *   <li>Retry on specific status codes or custom conditions
 * </ul>
 *
 * <p>Example usage:
 *
 * <pre>{@code
 * HttpClient baseClient = JavaHttpClient.create();
 * RetryPolicy policy = RetryPolicy.builder()
 *     .maxAttempts(3)
 *     .initialDelay(Duration.ofSeconds(1))
 *     .build();
 *
 * RetryableHttpClient client = new RetryableHttpClient(baseClient, policy);
 *
 * HttpRequest request = HttpRequest.builder("GET", URI.create("https://api.example.com/data"))
 *     .build();
 *
 * HttpResponse response = client.execute(request);
 * }</pre>
 */
public class RetryableHttpClient implements HttpClient {

    private final HttpClient delegate;
    private final RetryPolicy retryPolicy;

    /**
     * Creates a retryable HTTP client with a default retry policy.
     *
     * @param delegate the underlying HTTP client
     */
    public RetryableHttpClient(HttpClient delegate) {
        this(delegate, RetryPolicy.defaultPolicy());
    }

    /**
     * Creates a retryable HTTP client with a custom retry policy.
     *
     * @param delegate the underlying HTTP client
     * @param retryPolicy the retry policy
     */
    public RetryableHttpClient(HttpClient delegate, RetryPolicy retryPolicy) {
        this.delegate = delegate;
        this.retryPolicy = retryPolicy;
    }

    @Override
    public HttpResponse execute(HttpRequest request) throws IOException, InterruptedException {
        var attemptNumber = 0;
        IOException lastException = null;

        while (attemptNumber <= retryPolicy.maxAttempts()) {
            attemptNumber++;

            try {
                var response = delegate.execute(request);

                // Check if we should retry based on response
                if (attemptNumber <= retryPolicy.maxAttempts()
                        && retryPolicy.shouldRetry(response)) {
                    // Wait before retrying
                    var delayMillis = calculateDelayMillis(response, attemptNumber);
                    if (delayMillis > 0) {
                        TimeUnit.MILLISECONDS.sleep(delayMillis);
                    }
                    continue;
                }

                // Success or non-retryable response
                return response;

            } catch (IOException e) {
                lastException = e;

                // Only retry if we have attempts remaining
                if (attemptNumber <= retryPolicy.maxAttempts()) {
                    // Wait before retrying
                    var delayMillis = retryPolicy.calculateDelay(attemptNumber).toMillis();
                    if (delayMillis > 0) {
                        TimeUnit.MILLISECONDS.sleep(delayMillis);
                    }
                    continue;
                }

                // No more retries, throw the exception
                throw e;
            }
        }

        // Should never reach here, but throw last exception if we do
        if (lastException != null) {
            throw lastException;
        }

        throw new IOException("Request failed after " + attemptNumber + " attempts");
    }

    /**
     * Calculates delay before retry, respecting Retry-After header if present.
     *
     * @param response the HTTP response
     * @param attemptNumber the attempt number
     * @return delay in milliseconds
     */
    private long calculateDelayMillis(HttpResponse response, int attemptNumber) {
        // Check for Retry-After header (from 429 or 503 responses)
        var retryAfter = response.getHeader("Retry-After");
        if (retryAfter.isPresent()) {
            try {
                // Retry-After can be seconds
                var seconds = Long.parseLong(retryAfter.get());
                return TimeUnit.SECONDS.toMillis(seconds);
            } catch (NumberFormatException e) {
                // Or HTTP date (RFC 1123)
                try {
                    var retryTime =
                            java.time.ZonedDateTime.parse(
                                    retryAfter.get(),
                                    java.time.format.DateTimeFormatter.RFC_1123_DATE_TIME);
                    var delay =
                            java.time.Duration.between(
                                            java.time.Instant.now(), retryTime.toInstant())
                                    .toMillis();
                    return Math.max(0, delay);
                } catch (Exception ex) {
                    // Fall back if parsing fails
                }
            }
        }

        // Use retry policy delay
        return retryPolicy.calculateDelay(attemptNumber).toMillis();
    }

    @Override
    public void addRequestInterceptor(RequestInterceptor interceptor) {
        delegate.addRequestInterceptor(interceptor);
    }

    @Override
    public void addResponseInterceptor(ResponseInterceptor interceptor) {
        delegate.addResponseInterceptor(interceptor);
    }

    @Override
    public List<RequestInterceptor> getRequestInterceptors() {
        return delegate.getRequestInterceptors();
    }

    @Override
    public List<ResponseInterceptor> getResponseInterceptors() {
        return delegate.getResponseInterceptors();
    }

    @Override
    public void close() throws IOException {
        delegate.close();
    }

    /**
     * Gets the underlying HTTP client.
     *
     * @return the delegate HTTP client
     */
    public HttpClient getDelegate() {
        return delegate;
    }

    /**
     * Gets the retry policy.
     *
     * @return the retry policy
     */
    public RetryPolicy getRetryPolicy() {
        return retryPolicy;
    }
}
