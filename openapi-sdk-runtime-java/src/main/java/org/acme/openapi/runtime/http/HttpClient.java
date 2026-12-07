package org.acme.openapi.runtime.http;

import java.io.IOException;
import java.util.List;

/**
 * HTTP client abstraction for SDK operations.
 *
 * <p>Provides a simple interface for executing HTTP requests with support for interceptors and
 * retry mechanisms.
 *
 * <p>Implementations should handle:
 *
 * <ul>
 *   <li>Standard HTTP methods (GET, POST, PUT, PATCH, DELETE)
 *   <li>Request/response headers
 *   <li>Request body serialization
 *   <li>Response body deserialization
 *   <li>Connection pooling and timeouts
 * </ul>
 *
 * <p>Example usage:
 *
 * <pre>{@code
 * HttpClient client = new JavaHttpClient();
 * HttpRequest request = HttpRequest.builder("GET", URI.create("https://api.example.com/users"))
 *     .headers(Map.of("Accept", List.of("application/json")))
 *     .build();
 *
 * HttpResponse response = client.execute(request);
 * if (response.isSuccessful()) {
 *     byte[] body = response.body().orElse(new byte[0]);
 *     // Process response body
 * }
 * }</pre>
 */
public interface HttpClient {

    /**
     * Executes an HTTP request and returns the response.
     *
     * @param request the HTTP request to execute
     * @return the HTTP response
     * @throws IOException if the request fails due to network or I/O errors
     * @throws InterruptedException if the request is interrupted
     */
    HttpResponse execute(HttpRequest request) throws IOException, InterruptedException;

    /**
     * Adds a request interceptor.
     *
     * <p>Interceptors are executed in the order they are added, before the request is sent.
     *
     * @param interceptor the request interceptor
     */
    void addRequestInterceptor(RequestInterceptor interceptor);

    /**
     * Adds a response interceptor.
     *
     * <p>Interceptors are executed in the order they are added, after the response is received.
     *
     * @param interceptor the response interceptor
     */
    void addResponseInterceptor(ResponseInterceptor interceptor);

    /**
     * Gets all registered request interceptors.
     *
     * @return list of request interceptors
     */
    List<RequestInterceptor> getRequestInterceptors();

    /**
     * Gets all registered response interceptors.
     *
     * @return list of response interceptors
     */
    List<ResponseInterceptor> getResponseInterceptors();

    /**
     * Closes the HTTP client and releases resources.
     *
     * @throws IOException if an I/O error occurs
     */
    void close() throws IOException;
}
