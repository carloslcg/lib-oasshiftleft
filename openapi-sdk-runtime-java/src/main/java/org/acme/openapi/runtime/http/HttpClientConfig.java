package org.acme.openapi.runtime.http;

import java.time.Duration;

/**
 * Configuration for HTTP client creation.
 *
 * <p>Provides common configuration options that work across all HTTP client implementations:
 *
 * <ul>
 *   <li>Connection timeout
 *   <li>Request timeout
 *   <li>Follow redirects
 *   <li>HTTP version preference
 * </ul>
 *
 * <p>Example usage:
 *
 * <pre>{@code
 * HttpClientConfig config = HttpClientConfig.builder()
 *     .connectTimeout(Duration.ofSeconds(10))
 *     .requestTimeout(Duration.ofSeconds(30))
 *     .followRedirects(true)
 *     .httpVersion(HttpVersion.HTTP_2)
 *     .build();
 *
 * HttpClient client = HttpClientProvider.getDefault().create(config);
 * }</pre>
 */
public record HttpClientConfig(
        Duration connectTimeout,
        Duration requestTimeout,
        boolean followRedirects,
        HttpVersion httpVersion) {

    /**
     * Creates a builder for HttpClientConfig.
     *
     * @return new builder instance
     */
    public static Builder builder() {
        return new Builder();
    }

    /**
     * Creates default HTTP client configuration.
     *
     * <p>Defaults:
     *
     * <ul>
     *   <li>Connect timeout: 10 seconds
     *   <li>Request timeout: 30 seconds
     *   <li>Follow redirects: true
     *   <li>HTTP version: HTTP/2 with HTTP/1.1 fallback
     * </ul>
     *
     * @return default configuration
     */
    public static HttpClientConfig defaults() {
        return builder().build();
    }

    /** HTTP version preference. */
    public enum HttpVersion {
        /** HTTP/1.1 only */
        HTTP_1_1,
        /** HTTP/2 with HTTP/1.1 fallback (recommended) */
        HTTP_2
    }

    /** Builder for creating HttpClientConfig instances. */
    public static class Builder {
        private Duration connectTimeout = Duration.ofSeconds(10);
        private Duration requestTimeout = Duration.ofSeconds(30);
        private boolean followRedirects = true;
        private HttpVersion httpVersion = HttpVersion.HTTP_2;

        private Builder() {}

        /**
         * Sets the connection timeout.
         *
         * <p>Maximum time to establish a connection to the server.
         *
         * @param timeout connection timeout
         * @return this builder
         */
        public Builder connectTimeout(Duration timeout) {
            this.connectTimeout = timeout;
            return this;
        }

        /**
         * Sets the request timeout.
         *
         * <p>Maximum time for the entire request/response cycle.
         *
         * @param timeout request timeout
         * @return this builder
         */
        public Builder requestTimeout(Duration timeout) {
            this.requestTimeout = timeout;
            return this;
        }

        /**
         * Sets whether to follow HTTP redirects automatically.
         *
         * @param followRedirects true to follow redirects
         * @return this builder
         */
        public Builder followRedirects(boolean followRedirects) {
            this.followRedirects = followRedirects;
            return this;
        }

        /**
         * Sets the HTTP version preference.
         *
         * <p>HTTP_2 will attempt HTTP/2 and fall back to HTTP/1.1 if unavailable.
         *
         * @param version HTTP version
         * @return this builder
         */
        public Builder httpVersion(HttpVersion version) {
            this.httpVersion = version;
            return this;
        }

        /**
         * Builds the configuration.
         *
         * @return new HttpClientConfig instance
         */
        public HttpClientConfig build() {
            return new HttpClientConfig(
                    connectTimeout, requestTimeout, followRedirects, httpVersion);
        }
    }
}
