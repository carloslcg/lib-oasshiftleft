package org.acme.openapi.runtime.http;

/**
 * Service Provider Interface (SPI) for creating HTTP client implementations.
 *
 * <p>This allows generated SDKs to work with different HTTP client libraries through a pluggable
 * architecture. Implementations can provide support for:
 *
 * <ul>
 *   <li>Java 11+ HttpClient (default, zero dependencies)
 *   <li>OkHttp (popular third-party client)
 *   <li>Apache HttpClient (enterprise-grade client)
 *   <li>Custom implementations
 * </ul>
 *
 * <p>Example usage:
 *
 * <pre>{@code
 * // Use default Java HttpClient
 * HttpClient client = HttpClientProvider.getDefault().create();
 *
 * // Use OkHttp
 * HttpClient client = new OkHttpClientProvider().create();
 *
 * // With configuration
 * HttpClientProvider provider = HttpClientProvider.getDefault();
 * HttpClient client = provider.create(HttpClientConfig.builder()
 *     .connectTimeout(Duration.ofSeconds(10))
 *     .requestTimeout(Duration.ofSeconds(30))
 *     .build());
 * }</pre>
 */
public interface HttpClientProvider {

    /**
     * Creates an HTTP client with default configuration.
     *
     * @return new HTTP client instance
     */
    HttpClient create();

    /**
     * Creates an HTTP client with custom configuration.
     *
     * @param config client configuration
     * @return new HTTP client instance
     */
    HttpClient create(HttpClientConfig config);

    /**
     * Gets the name of this HTTP client implementation.
     *
     * <p>Used for identification and logging purposes.
     *
     * @return client name (e.g., "java", "okhttp", "apache")
     */
    String getName();

    /**
     * Checks if this provider is available in the current runtime.
     *
     * <p>Returns false if required dependencies are missing (e.g., OkHttp not on classpath).
     *
     * @return true if this provider can create HTTP clients
     */
    boolean isAvailable();

    /**
     * Gets the default HTTP client provider.
     *
     * <p>Returns JavaHttpClientProvider which requires no external dependencies (Java 11+).
     *
     * @return default provider
     */
    static HttpClientProvider getDefault() {
        return new JavaHttpClientProvider();
    }

    /**
     * Gets an HTTP client provider by name.
     *
     * <p>Supported names:
     *
     * <ul>
     *   <li>"java" - Java 11+ HttpClient (default)
     *   <li>"okhttp" - OkHttp client (requires okhttp dependency)
     *   <li>"apache" - Apache HttpClient (requires httpclient dependency)
     * </ul>
     *
     * @param name provider name
     * @return provider for the specified name
     * @throws IllegalArgumentException if provider not found or unavailable
     */
    static HttpClientProvider byName(String name) {
        return switch (name.toLowerCase()) {
            case "java" -> new JavaHttpClientProvider();
            case "okhttp" -> {
                OkHttpClientProvider provider = new OkHttpClientProvider();
                if (!provider.isAvailable()) {
                    throw new IllegalArgumentException(
                            "OkHttp provider requested but okhttp library not found on classpath");
                }
                yield provider;
            }
            case "apache" -> {
                ApacheHttpClientProvider provider = new ApacheHttpClientProvider();
                if (!provider.isAvailable()) {
                    throw new IllegalArgumentException(
                            "Apache HttpClient provider requested but httpclient library not found on"
                                    + " classpath");
                }
                yield provider;
            }
            default ->
                    throw new IllegalArgumentException(
                            "Unknown HTTP client provider: "
                                    + name
                                    + ". Supported: java, okhttp, apache");
        };
    }
}
