package org.acme.openapi.runtime.http;

/**
 * HTTP client provider using Apache HttpClient (https://hc.apache.org/).
 *
 * <p>This provider requires Apache HttpClient to be on the classpath as an optional dependency.
 * Features:
 *
 * <ul>
 *   <li>HTTP/1.1 support (HTTP/2 requires additional dependencies)
 *   <li>Connection pooling
 *   <li>Extensive configuration options
 *   <li>Enterprise-grade reliability
 *   <li>Long history of production use
 * </ul>
 *
 * <p>To use this provider, add Apache HttpClient dependency to your project:
 *
 * <pre>{@code
 * <dependency>
 *     <groupId>org.apache.httpcomponents.client5</groupId>
 *     <artifactId>httpclient5</artifactId>
 *     <version>5.3</version>
 * </dependency>
 * }</pre>
 *
 * <p>Example usage:
 *
 * <pre>{@code
 * HttpClientProvider provider = new ApacheHttpClientProvider();
 * if (provider.isAvailable()) {
 *     HttpClient client = provider.create();
 *     // Use client
 * } else {
 *     // Fall back to JavaHttpClientProvider
 * }
 * }</pre>
 */
public class ApacheHttpClientProvider implements HttpClientProvider {

    @Override
    public HttpClient create() {
        checkAvailability();
        return new ApacheHttpClientAdapter(buildDefaultApacheClient());
    }

    @Override
    public HttpClient create(HttpClientConfig config) {
        checkAvailability();
        return new ApacheHttpClientAdapter(buildConfiguredApacheClient(config));
    }

    @Override
    public String getName() {
        return "apache";
    }

    @Override
    public boolean isAvailable() {
        try {
            Class.forName("org.apache.hc.client5.http.impl.classic.CloseableHttpClient");
            return true;
        } catch (ClassNotFoundException e) {
            return false;
        }
    }

    private void checkAvailability() {
        if (!isAvailable()) {
            throw new IllegalStateException(
                    "Apache HttpClient not found on classpath. Add httpclient5 dependency to use"
                            + " ApacheHttpClientProvider.");
        }
    }

    private org.apache.hc.client5.http.impl.classic.CloseableHttpClient buildDefaultApacheClient() {
        return org.apache.hc.client5.http.impl.classic.HttpClients.custom()
                .setDefaultRequestConfig(
                        org.apache.hc.client5.http.config.RequestConfig.custom()
                                .setConnectTimeout(org.apache.hc.core5.util.Timeout.ofSeconds(10))
                                .setResponseTimeout(org.apache.hc.core5.util.Timeout.ofSeconds(30))
                                .setRedirectsEnabled(true)
                                .build())
                .build();
    }

    private org.apache.hc.client5.http.impl.classic.CloseableHttpClient buildConfiguredApacheClient(
            HttpClientConfig config) {
        return org.apache.hc.client5.http.impl.classic.HttpClients.custom()
                .setDefaultRequestConfig(
                        org.apache.hc.client5.http.config.RequestConfig.custom()
                                .setConnectTimeout(
                                        org.apache.hc.core5.util.Timeout.of(
                                                config.connectTimeout()))
                                .setResponseTimeout(
                                        org.apache.hc.core5.util.Timeout.of(
                                                config.requestTimeout()))
                                .setRedirectsEnabled(config.followRedirects())
                                .build())
                .build();
    }

    /**
     * Adapter that wraps Apache HttpClient to implement our HttpClient interface.
     *
     * <p>This allows Apache HttpClient to be used through our unified HTTP client abstraction.
     */
    private static class ApacheHttpClientAdapter implements HttpClient {
        private final org.apache.hc.client5.http.impl.classic.CloseableHttpClient apacheClient;
        private final java.util.List<RequestInterceptor> requestInterceptors =
                new java.util.concurrent.CopyOnWriteArrayList<>();
        private final java.util.List<ResponseInterceptor> responseInterceptors =
                new java.util.concurrent.CopyOnWriteArrayList<>();

        ApacheHttpClientAdapter(
                org.apache.hc.client5.http.impl.classic.CloseableHttpClient apacheClient) {
            this.apacheClient = apacheClient;
        }

        @Override
        public HttpResponse execute(HttpRequest request)
                throws java.io.IOException, InterruptedException {
            // Apply request interceptors
            HttpRequest interceptedRequest = request;
            for (RequestInterceptor interceptor : requestInterceptors) {
                interceptedRequest = interceptor.intercept(interceptedRequest);
            }

            // Convert to Apache HttpClient request
            org.apache.hc.core5.http.ClassicHttpRequest apacheRequest =
                    createApacheRequest(interceptedRequest);

            // Execute request
            return apacheClient.execute(
                    apacheRequest,
                    response -> {
                        // Convert response
                        int statusCode = response.getCode();
                        java.util.Map<String, java.util.List<String>> headers =
                                convertHeaders(response.getHeaders());

                        byte[] responseBody =
                                response.getEntity() != null
                                        ? org.apache.hc.core5.http.io.entity.EntityUtils
                                                .toByteArray(response.getEntity())
                                        : new byte[0];

                        HttpResponse httpResponse =
                                new HttpResponse(
                                        statusCode,
                                        headers,
                                        responseBody.length > 0
                                                ? java.util.Optional.of(responseBody)
                                                : java.util.Optional.empty());

                        // Apply response interceptors
                        HttpResponse interceptedResponse = httpResponse;
                        for (ResponseInterceptor interceptor : responseInterceptors) {
                            interceptedResponse = interceptor.intercept(interceptedResponse);
                        }

                        return interceptedResponse;
                    });
        }

        private org.apache.hc.core5.http.ClassicHttpRequest createApacheRequest(
                HttpRequest request) {
            // Create request based on method
            org.apache.hc.core5.http.ClassicHttpRequest apacheRequest =
                    switch (request.method().toUpperCase()) {
                        case "GET" ->
                                new org.apache.hc.client5.http.classic.methods.HttpGet(
                                        request.uri());
                        case "POST" ->
                                new org.apache.hc.client5.http.classic.methods.HttpPost(
                                        request.uri());
                        case "PUT" ->
                                new org.apache.hc.client5.http.classic.methods.HttpPut(
                                        request.uri());
                        case "DELETE" ->
                                new org.apache.hc.client5.http.classic.methods.HttpDelete(
                                        request.uri());
                        case "PATCH" ->
                                new org.apache.hc.client5.http.classic.methods.HttpPatch(
                                        request.uri());
                        case "HEAD" ->
                                new org.apache.hc.client5.http.classic.methods.HttpHead(
                                        request.uri());
                        case "OPTIONS" ->
                                new org.apache.hc.client5.http.classic.methods.HttpOptions(
                                        request.uri());
                        default ->
                                throw new IllegalArgumentException(
                                        "Unsupported HTTP method: " + request.method());
                    };

            // Add headers
            request.headers()
                    .forEach(
                            (name, values) -> {
                                for (String value : values) {
                                    apacheRequest.addHeader(name, value);
                                }
                            });

            // Add body for methods that support it
            if (request.body().isPresent()
                    && apacheRequest instanceof org.apache.hc.core5.http.HttpEntityContainer) {
                org.apache.hc.core5.http.io.entity.ByteArrayEntity entity =
                        new org.apache.hc.core5.http.io.entity.ByteArrayEntity(
                                request.body().get(),
                                request.contentType()
                                        .map(org.apache.hc.core5.http.ContentType::parse)
                                        .orElse(null));
                ((org.apache.hc.core5.http.HttpEntityContainer) apacheRequest).setEntity(entity);
            }

            return apacheRequest;
        }

        private java.util.Map<String, java.util.List<String>> convertHeaders(
                org.apache.hc.core5.http.Header[] headers) {
            java.util.Map<String, java.util.List<String>> result = new java.util.HashMap<>();
            for (org.apache.hc.core5.http.Header header : headers) {
                result.computeIfAbsent(header.getName(), k -> new java.util.ArrayList<>())
                        .add(header.getValue());
            }
            return result;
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
            apacheClient.close();
        }
    }
}
