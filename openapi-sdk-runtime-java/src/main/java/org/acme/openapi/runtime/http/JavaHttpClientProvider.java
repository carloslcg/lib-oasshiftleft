package org.acme.openapi.runtime.http;

import java.net.http.HttpClient.Redirect;
import java.net.http.HttpClient.Version;

/**
 * HTTP client provider using Java 11+ java.net.http.HttpClient.
 *
 * <p>This is the default provider requiring zero external dependencies. Features:
 *
 * <ul>
 *   <li>HTTP/2 support with HTTP/1.1 fallback
 *   <li>Connection pooling and keepalive
 *   <li>Native JDK implementation (no extra dependencies)
 *   <li>Always available in Java 11+
 * </ul>
 *
 * <p>Example usage:
 *
 * <pre>{@code
 * // With default configuration
 * HttpClient client = new JavaHttpClientProvider().create();
 *
 * // With custom configuration
 * HttpClientConfig config = HttpClientConfig.builder()
 *     .connectTimeout(Duration.ofSeconds(10))
 *     .requestTimeout(Duration.ofSeconds(30))
 *     .build();
 * HttpClient client = new JavaHttpClientProvider().create(config);
 * }</pre>
 */
public class JavaHttpClientProvider implements HttpClientProvider {

    @Override
    public HttpClient create() {
        return JavaHttpClient.create();
    }

    @Override
    public HttpClient create(HttpClientConfig config) {
        JavaHttpClient.Builder builder =
                JavaHttpClient.builder()
                        .connectTimeout(config.connectTimeout())
                        .requestTimeout(config.requestTimeout())
                        .redirectPolicy(config.followRedirects() ? Redirect.NORMAL : Redirect.NEVER)
                        .httpVersion(convertHttpVersion(config.httpVersion()));

        return builder.build();
    }

    @Override
    public String getName() {
        return "java";
    }

    @Override
    public boolean isAvailable() {
        // Always available in Java 11+
        return true;
    }

    /**
     * Converts our HttpClientConfig.HttpVersion to java.net.http.HttpClient.Version.
     *
     * @param version our HTTP version enum
     * @return java.net.http version enum
     */
    private Version convertHttpVersion(HttpClientConfig.HttpVersion version) {
        return switch (version) {
            case HTTP_1_1 -> Version.HTTP_1_1;
            case HTTP_2 -> Version.HTTP_2;
        };
    }
}
