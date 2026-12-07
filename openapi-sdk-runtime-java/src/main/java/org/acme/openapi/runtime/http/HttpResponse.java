package org.acme.openapi.runtime.http;

import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * HTTP response representation from API operations.
 *
 * <p>Immutable response object containing status code, headers, and response body.
 *
 * @param statusCode HTTP status code (200, 404, 429, etc.)
 * @param headers response headers (may include rate limiting and ETag headers)
 * @param body response body bytes (optional)
 */
public record HttpResponse(
        int statusCode, Map<String, List<String>> headers, Optional<byte[]> body) {

    /**
     * Creates an HTTP response.
     *
     * @param statusCode HTTP status code
     * @param headers response headers
     * @param body response body
     * @return new HttpResponse instance
     */
    public static HttpResponse of(int statusCode, Map<String, List<String>> headers, byte[] body) {
        return new HttpResponse(statusCode, headers, Optional.ofNullable(body));
    }

    /**
     * Creates an HTTP response without a body.
     *
     * @param statusCode HTTP status code
     * @param headers response headers
     * @return new HttpResponse instance
     */
    public static HttpResponse withoutBody(int statusCode, Map<String, List<String>> headers) {
        return new HttpResponse(statusCode, headers, Optional.empty());
    }

    /**
     * Checks if response was successful (2xx status code).
     *
     * @return true if status code is 2xx
     */
    public boolean isSuccessful() {
        return statusCode >= 200 && statusCode < 300;
    }

    /**
     * Checks if response is a client error (4xx status code).
     *
     * @return true if status code is 4xx
     */
    public boolean isClientError() {
        return statusCode >= 400 && statusCode < 500;
    }

    /**
     * Checks if response is a server error (5xx status code).
     *
     * @return true if status code is 5xx
     */
    public boolean isServerError() {
        return statusCode >= 500 && statusCode < 600;
    }

    /**
     * Gets header value by name (case-insensitive).
     *
     * @param name header name
     * @return first header value if present
     */
    public Optional<String> getHeader(String name) {
        return headers.entrySet().stream()
                .filter(e -> e.getKey().equalsIgnoreCase(name))
                .map(Map.Entry::getValue)
                .filter(list -> !list.isEmpty())
                .map(list -> list.get(0))
                .findFirst();
    }

    /**
     * Gets all header values by name (case-insensitive).
     *
     * @param name header name
     * @return list of header values
     */
    public List<String> getHeaders(String name) {
        return headers.entrySet().stream()
                .filter(e -> e.getKey().equalsIgnoreCase(name))
                .map(Map.Entry::getValue)
                .findFirst()
                .orElse(List.of());
    }
}
