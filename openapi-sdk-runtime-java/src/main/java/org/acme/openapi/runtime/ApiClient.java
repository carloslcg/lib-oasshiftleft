package org.acme.openapi.runtime;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.IOException;
import java.net.URI;
import java.net.URISyntaxException;
import java.time.Duration;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.acme.openapi.runtime.http.HttpClient;
import org.acme.openapi.runtime.http.HttpRequest;
import org.acme.openapi.runtime.http.HttpResponse;
import org.acme.openapi.runtime.http.JavaHttpClient;
import org.acme.openapi.runtime.http.RateLimitInterceptor;
import org.acme.openapi.runtime.http.RetryPolicy;
import org.acme.openapi.runtime.http.RetryableHttpClient;

/**
 * API client for making HTTP requests to OpenAPI-defined endpoints.
 *
 * <p>Provides:
 *
 * <ul>
 *   <li>HTTP client configuration (timeouts, retries, rate limiting)
 *   <li>JSON serialization/deserialization
 *   <li>Request/response handling
 *   <li>Base URL management
 *   <li>Authentication header injection
 * </ul>
 *
 * <p>Example usage:
 *
 * <pre>{@code
 * ApiClient client = ApiClient.builder()
 *     .baseUrl("https://api.example.com")
 *     .connectTimeout(Duration.ofSeconds(10))
 *     .requestTimeout(Duration.ofSeconds(30))
 *     .enableRetry(true)
 *     .maxRetries(3)
 *     .build();
 *
 * UsersApi usersApi = new UsersApi(client);
 * List<User> users = usersApi.getUsers();
 * }</pre>
 */
public class ApiClient {

    private final String baseUrl;
    private final HttpClient httpClient;
    private final ObjectMapper objectMapper;
    private final RateLimitInterceptor rateLimitInterceptor;
    private final Map<String, String> defaultHeaders;

    private ApiClient(Builder builder) {
        this.baseUrl = builder.baseUrl.endsWith("/") ? builder.baseUrl : builder.baseUrl + "/";
        this.objectMapper = builder.objectMapper;
        this.defaultHeaders = new HashMap<>(builder.defaultHeaders);
        this.rateLimitInterceptor =
                builder.enableRateLimiting ? RateLimitInterceptor.create() : null;
        this.httpClient = buildHttpClient(builder);
    }

    private HttpClient buildHttpClient(Builder builder) {
        if (builder.httpClient != null) {
            return builder.httpClient;
        }

        var clientBuilder =
                JavaHttpClient.builder()
                        .connectTimeout(builder.connectTimeout)
                        .requestTimeout(builder.requestTimeout);

        if (rateLimitInterceptor != null) {
            clientBuilder.addResponseInterceptor(rateLimitInterceptor);
        }

        var client = clientBuilder.build();

        if (builder.enableRetry) {
            var retryPolicy =
                    RetryPolicy.builder()
                            .maxAttempts(builder.maxRetries)
                            .initialDelay(builder.retryInitialDelay)
                            .maxDelay(builder.retryMaxDelay)
                            .build();
            return new RetryableHttpClient(client, retryPolicy);
        }

        return client;
    }

    public static Builder builder() {
        return new Builder();
    }

    public static ApiClient create(String baseUrl) {
        return builder().baseUrl(baseUrl).build();
    }

    /**
     * Executes an HTTP request and returns the response.
     *
     * @param method HTTP method (GET, POST, PUT, PATCH, DELETE)
     * @param path relative path (will be appended to base URL)
     * @param queryParams query parameters
     * @param headers request headers
     * @param body request body (optional)
     * @param contentType content type (optional)
     * @return HTTP response
     * @throws IOException if the request fails
     * @throws InterruptedException if the request is interrupted
     */
    public HttpResponse execute(
            String method,
            String path,
            Map<String, List<String>> queryParams,
            Map<String, List<String>> headers,
            byte[] body,
            String contentType)
            throws IOException, InterruptedException {

        var uri = buildUri(path, queryParams);

        Map<String, List<String>> allHeaders =
                new HashMap<>(
                        this.defaultHeaders.entrySet().stream()
                                .collect(
                                        HashMap::new,
                                        (m, e) -> m.put(e.getKey(), List.of(e.getValue())),
                                        HashMap::putAll));
        allHeaders.putAll(headers);

        var requestBuilder = HttpRequest.builder(method, uri).headers(allHeaders);

        if (body != null) {
            requestBuilder.body(body);
        }

        if (contentType != null) {
            requestBuilder.contentType(contentType);
        }

        var request = requestBuilder.build();
        return httpClient.execute(request);
    }

    public byte[] serialize(Object obj) throws IOException {
        return objectMapper.writeValueAsBytes(obj);
    }

    public <T> T deserialize(byte[] bytes, Class<T> type) throws IOException {
        return objectMapper.readValue(bytes, type);
    }

    public String getBaseUrl() {
        return baseUrl;
    }

    public HttpClient getHttpClient() {
        return httpClient;
    }

    public ObjectMapper getObjectMapper() {
        return objectMapper;
    }

    public RateLimitInterceptor getRateLimitInterceptor() {
        return rateLimitInterceptor;
    }

    public void setDefaultHeader(String name, String value) {
        defaultHeaders.put(name, value);
    }

    public void removeDefaultHeader(String name) {
        defaultHeaders.remove(name);
    }

    public Map<String, String> getDefaultHeaders() {
        return new HashMap<>(defaultHeaders);
    }

    private URI buildUri(String path, Map<String, List<String>> queryParams) {
        try {
            var url = baseUrl + (path.startsWith("/") ? path.substring(1) : path);

            if (queryParams != null && !queryParams.isEmpty()) {
                var query = new StringBuilder();
                for (var entry : queryParams.entrySet()) {
                    for (var value : entry.getValue()) {
                        if (query.length() > 0) {
                            query.append("&");
                        }
                        query.append(entry.getKey()).append("=").append(value);
                    }
                }
                url += "?" + query;
            }

            return new URI(url);
        } catch (URISyntaxException e) {
            throw new IllegalArgumentException("Invalid URI: " + path, e);
        }
    }

    /** Builder for creating ApiClient instances with custom configuration. */
    public static class Builder {
        private String baseUrl = "http://localhost:8080";
        private Duration connectTimeout = Duration.ofSeconds(10);
        private Duration requestTimeout = Duration.ofSeconds(30);
        private ObjectMapper objectMapper = new ObjectMapper();
        private HttpClient httpClient;
        private boolean enableRetry = true;
        private int maxRetries = 3;
        private Duration retryInitialDelay = Duration.ofSeconds(1);
        private Duration retryMaxDelay = Duration.ofSeconds(60);
        private boolean enableRateLimiting = true;
        private final Map<String, String> defaultHeaders = new HashMap<>();

        private Builder() {}

        public Builder baseUrl(String baseUrl) {
            this.baseUrl = baseUrl;
            return this;
        }

        public Builder connectTimeout(Duration timeout) {
            this.connectTimeout = timeout;
            return this;
        }

        public Builder requestTimeout(Duration timeout) {
            this.requestTimeout = timeout;
            return this;
        }

        public Builder objectMapper(ObjectMapper objectMapper) {
            this.objectMapper = objectMapper;
            return this;
        }

        public Builder httpClient(HttpClient httpClient) {
            this.httpClient = httpClient;
            return this;
        }

        public Builder enableRetry(boolean enable) {
            this.enableRetry = enable;
            return this;
        }

        public Builder maxRetries(int maxRetries) {
            this.maxRetries = maxRetries;
            return this;
        }

        public Builder retryInitialDelay(Duration delay) {
            this.retryInitialDelay = delay;
            return this;
        }

        public Builder retryMaxDelay(Duration delay) {
            this.retryMaxDelay = delay;
            return this;
        }

        public Builder enableRateLimiting(boolean enable) {
            this.enableRateLimiting = enable;
            return this;
        }

        public Builder addDefaultHeader(String name, String value) {
            this.defaultHeaders.put(name, value);
            return this;
        }

        public ApiClient build() {
            return new ApiClient(this);
        }
    }
}
