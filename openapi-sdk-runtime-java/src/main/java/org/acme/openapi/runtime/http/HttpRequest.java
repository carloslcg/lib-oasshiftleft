package org.acme.openapi.runtime.http;

import java.net.URI;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * HTTP request representation for SDK operations.
 *
 * <p>Immutable request object supporting standard HTTP operations with headers, query parameters,
 * and body content.
 *
 * @param method HTTP method (GET, POST, PUT, PATCH, DELETE, etc.)
 * @param uri request URI with path and query parameters
 * @param headers HTTP headers
 * @param body request body (optional)
 * @param contentType Content-Type header value (optional)
 */
public record HttpRequest(
        String method,
        URI uri,
        Map<String, List<String>> headers,
        Optional<byte[]> body,
        Optional<String> contentType) {

    /**
     * Creates an HTTP request builder.
     *
     * @param method HTTP method
     * @param uri request URI
     * @return new builder instance
     */
    public static Builder builder(String method, URI uri) {
        return new Builder(method, uri);
    }

    /** Builder for creating HTTP requests. */
    public static class Builder {
        private final String method;
        private final URI uri;
        private Map<String, List<String>> headers = Map.of();
        private Optional<byte[]> body = Optional.empty();
        private Optional<String> contentType = Optional.empty();

        private Builder(String method, URI uri) {
            this.method = method;
            this.uri = uri;
        }

        public Builder headers(Map<String, List<String>> headers) {
            this.headers = headers;
            return this;
        }

        public Builder body(byte[] body) {
            this.body = Optional.of(body);
            return this;
        }

        public Builder contentType(String contentType) {
            this.contentType = Optional.of(contentType);
            return this;
        }

        public HttpRequest build() {
            return new HttpRequest(method, uri, headers, body, contentType);
        }
    }
}
