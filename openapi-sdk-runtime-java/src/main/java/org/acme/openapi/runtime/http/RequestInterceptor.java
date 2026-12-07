package org.acme.openapi.runtime.http;

/**
 * Interceptor for modifying HTTP requests before they are sent.
 *
 * <p>Request interceptors can be used to:
 *
 * <ul>
 *   <li>Add authentication headers
 *   <li>Add custom headers (User-Agent, API keys, etc.)
 *   <li>Log requests
 *   <li>Modify request parameters
 * </ul>
 *
 * <p>Example usage:
 *
 * <pre>{@code
 * RequestInterceptor authInterceptor = request -> {
 *     Map<String, List<String>> headers = new HashMap<>(request.headers());
 *     headers.put("Authorization", List.of("Bearer " + token));
 *     return new HttpRequest(
 *         request.method(),
 *         request.uri(),
 *         headers,
 *         request.body(),
 *         request.contentType()
 *     );
 * };
 *
 * httpClient.addRequestInterceptor(authInterceptor);
 * }</pre>
 */
@FunctionalInterface
public interface RequestInterceptor {

    /**
     * Intercepts and potentially modifies an HTTP request.
     *
     * @param request the original HTTP request
     * @return the modified HTTP request (or the original if no modification needed)
     */
    HttpRequest intercept(HttpRequest request);
}
