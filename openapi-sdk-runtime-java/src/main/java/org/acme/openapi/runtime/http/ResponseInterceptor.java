package org.acme.openapi.runtime.http;

/**
 * Interceptor for processing HTTP responses after they are received.
 *
 * <p>Response interceptors can be used to:
 *
 * <ul>
 *   <li>Extract rate limiting information from headers
 *   <li>Log responses
 *   <li>Handle common error responses
 *   <li>Transform response data
 * </ul>
 *
 * <p>Example usage:
 *
 * <pre>{@code
 * ResponseInterceptor rateLimitInterceptor = response -> {
 *     if (response.getHeader("X-RateLimit-Remaining").isPresent()) {
 *         int remaining = Integer.parseInt(response.getHeader("X-RateLimit-Remaining").get());
 *         if (remaining < 10) {
 *             logger.warn("Rate limit nearly exceeded: {} requests remaining", remaining);
 *         }
 *     }
 *     return response;
 * };
 *
 * httpClient.addResponseInterceptor(rateLimitInterceptor);
 * }</pre>
 */
@FunctionalInterface
public interface ResponseInterceptor {

    /**
     * Intercepts and potentially modifies an HTTP response.
     *
     * @param response the original HTTP response
     * @return the modified HTTP response (or the original if no modification needed)
     */
    HttpResponse intercept(HttpResponse response);
}
