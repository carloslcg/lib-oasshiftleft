package org.acme.openapi.runtime.http;

/**
 * HTTP client provider using OkHttp (https://square.github.io/okhttp/).
 *
 * <p>This provider requires OkHttp to be on the classpath as an optional dependency. Features:
 *
 * <ul>
 *   <li>HTTP/2 and HTTP/1.1 support
 *   <li>Connection pooling
 *   <li>Response caching
 *   <li>Automatic gzip compression
 *   <li>Battle-tested in production
 * </ul>
 *
 * <p>To use this provider, add OkHttp dependency to your project:
 *
 * <pre>{@code
 * <dependency>
 *     <groupId>com.squareup.okhttp3</groupId>
 *     <artifactId>okhttp</artifactId>
 *     <version>4.12.0</version>
 * </dependency>
 * }</pre>
 *
 * <p>Example usage:
 *
 * <pre>{@code
 * HttpClientProvider provider = new OkHttpClientProvider();
 * if (provider.isAvailable()) {
 *     HttpClient client = provider.create();
 *     // Use client
 * } else {
 *     // Fall back to JavaHttpClientProvider
 * }
 * }</pre>
 */
public class OkHttpClientProvider implements HttpClientProvider {

    @Override
    public HttpClient create() {
        checkAvailability();
        return new OkHttpClientAdapter(buildDefaultOkHttpClient());
    }

    @Override
    public HttpClient create(HttpClientConfig config) {
        checkAvailability();
        return new OkHttpClientAdapter(buildConfiguredOkHttpClient(config));
    }

    @Override
    public String getName() {
        return "okhttp";
    }

    @Override
    public boolean isAvailable() {
        try {
            Class.forName("okhttp3.OkHttpClient");
            return true;
        } catch (ClassNotFoundException e) {
            return false;
        }
    }

    private void checkAvailability() {
        if (!isAvailable()) {
            throw new IllegalStateException(
                    "OkHttp not found on classpath. Add okhttp dependency to use"
                            + " OkHttpClientProvider.");
        }
    }

    private okhttp3.OkHttpClient buildDefaultOkHttpClient() {
        return new okhttp3.OkHttpClient.Builder()
                .connectTimeout(java.time.Duration.ofSeconds(10))
                .readTimeout(java.time.Duration.ofSeconds(30))
                .followRedirects(true)
                .build();
    }

    private okhttp3.OkHttpClient buildConfiguredOkHttpClient(HttpClientConfig config) {
        return new okhttp3.OkHttpClient.Builder()
                .connectTimeout(config.connectTimeout())
                .readTimeout(config.requestTimeout())
                .followRedirects(config.followRedirects())
                .build();
    }

    /**
     * Adapter that wraps OkHttp client to implement our HttpClient interface.
     *
     * <p>This allows OkHttp to be used through our unified HTTP client abstraction.
     */
    private static class OkHttpClientAdapter implements HttpClient {
        private final okhttp3.OkHttpClient okHttpClient;
        private final java.util.List<RequestInterceptor> requestInterceptors =
                new java.util.concurrent.CopyOnWriteArrayList<>();
        private final java.util.List<ResponseInterceptor> responseInterceptors =
                new java.util.concurrent.CopyOnWriteArrayList<>();

        OkHttpClientAdapter(okhttp3.OkHttpClient okHttpClient) {
            this.okHttpClient = okHttpClient;
        }

        @Override
        public HttpResponse execute(HttpRequest request)
                throws java.io.IOException, InterruptedException {
            // Apply request interceptors
            HttpRequest interceptedRequest = request;
            for (RequestInterceptor interceptor : requestInterceptors) {
                interceptedRequest = interceptor.intercept(interceptedRequest);
            }

            // Convert to OkHttp request
            okhttp3.Request.Builder requestBuilder =
                    new okhttp3.Request.Builder().url(interceptedRequest.uri().toURL());

            // Add headers
            interceptedRequest
                    .headers()
                    .forEach(
                            (name, values) -> {
                                for (String value : values) {
                                    requestBuilder.addHeader(name, value);
                                }
                            });

            // Set method and body
            final HttpRequest finalRequest =
                    interceptedRequest; // Make effectively final for lambda
            okhttp3.RequestBody body =
                    finalRequest
                            .body()
                            .map(
                                    bytes ->
                                            okhttp3.RequestBody.create(
                                                    bytes,
                                                    finalRequest
                                                            .contentType()
                                                            .map(okhttp3.MediaType::parse)
                                                            .orElse(null)))
                            .orElse(null);

            requestBuilder.method(finalRequest.method(), body);

            // Execute request
            okhttp3.Request okHttpRequest = requestBuilder.build();
            try (okhttp3.Response okHttpResponse = okHttpClient.newCall(okHttpRequest).execute()) {
                // Convert response
                java.util.Map<String, java.util.List<String>> headers =
                        okHttpResponse.headers().toMultimap();

                byte[] responseBody =
                        okHttpResponse.body() != null ? okHttpResponse.body().bytes() : new byte[0];

                HttpResponse response =
                        new HttpResponse(
                                okHttpResponse.code(),
                                headers,
                                responseBody.length > 0
                                        ? java.util.Optional.of(responseBody)
                                        : java.util.Optional.empty());

                // Apply response interceptors
                HttpResponse interceptedResponse = response;
                for (ResponseInterceptor interceptor : responseInterceptors) {
                    interceptedResponse = interceptor.intercept(interceptedResponse);
                }

                return interceptedResponse;
            }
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
        public java.util.List<RequestInterceptor> getRequestInterceptors() {
            return java.util.List.copyOf(requestInterceptors);
        }

        @Override
        public java.util.List<ResponseInterceptor> getResponseInterceptors() {
            return java.util.List.copyOf(responseInterceptors);
        }

        @Override
        public void close() throws java.io.IOException {
            okHttpClient.dispatcher().executorService().shutdown();
            okHttpClient.connectionPool().evictAll();
        }
    }
}
