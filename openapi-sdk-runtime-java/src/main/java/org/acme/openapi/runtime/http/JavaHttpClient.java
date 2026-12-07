package org.acme.openapi.runtime.http;

import java.io.IOException;
import java.net.http.HttpClient.Redirect;
import java.net.http.HttpClient.Version;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * HTTP client implementation using Java 11+ java.net.http.HttpClient.
 *
 * <p>Features:
 *
 * <ul>
 *   <li>HTTP/2 support with HTTP/1.1 fallback
 *   <li>Connection pooling and keepalive
 *   <li>Configurable timeouts
 *   <li>Request/response interceptors
 *   <li>Automatic redirect handling
 * </ul>
 *
 * <p>Example usage:
 *
 * <pre>{@code
 * JavaHttpClient client = JavaHttpClient.builder()
 *     .connectTimeout(Duration.ofSeconds(10))
 *     .requestTimeout(Duration.ofSeconds(30))
 *     .build();
 *
 * HttpRequest request = HttpRequest.builder("GET", URI.create("https://api.example.com/users"))
 *     .build();
 *
 * HttpResponse response = client.execute(request);
 * }</pre>
 */
public class JavaHttpClient implements HttpClient {

    private final java.net.http.HttpClient underlying;
    private final Duration requestTimeout;
    private final List<RequestInterceptor> requestInterceptors;
    private final List<ResponseInterceptor> responseInterceptors;

    private JavaHttpClient(Builder builder) {
        this.underlying = builder.buildUnderlyingClient();
        this.requestTimeout = builder.requestTimeout;
        this.requestInterceptors = new CopyOnWriteArrayList<>(builder.requestInterceptors);
        this.responseInterceptors = new CopyOnWriteArrayList<>(builder.responseInterceptors);
    }

    /**
     * Creates a new builder for configuring a JavaHttpClient.
     *
     * @return new builder instance
     */
    public static Builder builder() {
        return new Builder();
    }

    /**
     * Creates a JavaHttpClient with default configuration.
     *
     * @return new JavaHttpClient instance
     */
    public static JavaHttpClient create() {
        return builder().build();
    }

    @Override
    public HttpResponse execute(HttpRequest request) throws IOException, InterruptedException {
        // Apply request interceptors
        HttpRequest interceptedRequest = request;
        for (RequestInterceptor interceptor : requestInterceptors) {
            interceptedRequest = interceptor.intercept(interceptedRequest);
        }

        // Convert to java.net.http.HttpRequest
        java.net.http.HttpRequest.Builder requestBuilder =
                java.net.http.HttpRequest.newBuilder()
                        .uri(interceptedRequest.uri())
                        .timeout(requestTimeout);

        // Add headers
        interceptedRequest
                .headers()
                .forEach(
                        (name, values) -> {
                            for (String value : values) {
                                requestBuilder.header(name, value);
                            }
                        });

        // Set method and body
        java.net.http.HttpRequest.BodyPublisher bodyPublisher =
                interceptedRequest
                        .body()
                        .map(java.net.http.HttpRequest.BodyPublishers::ofByteArray)
                        .orElse(java.net.http.HttpRequest.BodyPublishers.noBody());

        requestBuilder.method(interceptedRequest.method(), bodyPublisher);

        // Add Content-Type if present
        interceptedRequest
                .contentType()
                .ifPresent(contentType -> requestBuilder.header("Content-Type", contentType));

        // Execute request
        java.net.http.HttpRequest javaRequest = requestBuilder.build();
        java.net.http.HttpResponse<byte[]> javaResponse =
                underlying.send(javaRequest, java.net.http.HttpResponse.BodyHandlers.ofByteArray());

        // Convert response
        HttpResponse response =
                new HttpResponse(
                        javaResponse.statusCode(),
                        javaResponse.headers().map(),
                        javaResponse.body().length > 0
                                ? java.util.Optional.of(javaResponse.body())
                                : java.util.Optional.empty());

        // Apply response interceptors
        HttpResponse interceptedResponse = response;
        for (ResponseInterceptor interceptor : responseInterceptors) {
            interceptedResponse = interceptor.intercept(interceptedResponse);
        }

        return interceptedResponse;
    }

    @Override
    public void addRequestInterceptor(RequestInterceptor interceptor) {
        requestInterceptors.add(interceptor);
    }

    @Override
    public void addResponseInterceptor(ResponseInterceptor interceptor) {
        responseInterceptors.add(interceptor);
    }

    @Override
    public List<RequestInterceptor> getRequestInterceptors() {
        return List.copyOf(requestInterceptors);
    }

    @Override
    public List<ResponseInterceptor> getResponseInterceptors() {
        return List.copyOf(responseInterceptors);
    }

    @Override
    public void close() {
        // Java HttpClient doesn't require explicit closing
        // Connection pool is managed automatically
    }

    /** Builder for creating JavaHttpClient instances with custom configuration. */
    public static class Builder {
        private Duration connectTimeout = Duration.ofSeconds(10);
        private Duration requestTimeout = Duration.ofSeconds(30);
        private Version httpVersion = Version.HTTP_2;
        private Redirect redirectPolicy = Redirect.NORMAL;
        private final List<RequestInterceptor> requestInterceptors = new ArrayList<>();
        private final List<ResponseInterceptor> responseInterceptors = new ArrayList<>();

        private Builder() {}

        /**
         * Sets the connection timeout.
         *
         * @param timeout connection timeout duration
         * @return this builder
         */
        public Builder connectTimeout(Duration timeout) {
            this.connectTimeout = timeout;
            return this;
        }

        /**
         * Sets the request timeout.
         *
         * @param timeout request timeout duration
         * @return this builder
         */
        public Builder requestTimeout(Duration timeout) {
            this.requestTimeout = timeout;
            return this;
        }

        /**
         * Sets the HTTP version preference.
         *
         * @param version HTTP version (HTTP_1_1 or HTTP_2)
         * @return this builder
         */
        public Builder httpVersion(Version version) {
            this.httpVersion = version;
            return this;
        }

        /**
         * Sets the redirect policy.
         *
         * @param policy redirect policy (NEVER, ALWAYS, NORMAL)
         * @return this builder
         */
        public Builder redirectPolicy(Redirect policy) {
            this.redirectPolicy = policy;
            return this;
        }

        /**
         * Adds a request interceptor.
         *
         * @param interceptor request interceptor
         * @return this builder
         */
        public Builder addRequestInterceptor(RequestInterceptor interceptor) {
            this.requestInterceptors.add(interceptor);
            return this;
        }

        /**
         * Adds a response interceptor.
         *
         * @param interceptor response interceptor
         * @return this builder
         */
        public Builder addResponseInterceptor(ResponseInterceptor interceptor) {
            this.responseInterceptors.add(interceptor);
            return this;
        }

        /**
         * Builds the JavaHttpClient.
         *
         * @return new JavaHttpClient instance
         */
        public JavaHttpClient build() {
            return new JavaHttpClient(this);
        }

        private java.net.http.HttpClient buildUnderlyingClient() {
            return java.net.http.HttpClient.newBuilder()
                    .connectTimeout(connectTimeout)
                    .version(httpVersion)
                    .followRedirects(redirectPolicy)
                    .build();
        }
    }
}
