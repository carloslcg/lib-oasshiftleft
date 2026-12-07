package org.acme.openapi.runtime.http;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;
import org.assertj.core.api.WithAssertions;
import org.junit.jupiter.api.Test;

/**
 * Tests for JavaHttpClientProvider.
 *
 * <p>Validates that the default HTTP client provider works correctly with both default and custom
 * configuration.
 */
class JavaHttpClientProviderTest implements WithAssertions {

    @Test
    void shouldCreateClientWithDefaultConfiguration() {
        // Given
        JavaHttpClientProvider provider = new JavaHttpClientProvider();

        // When
        HttpClient client = provider.create();

        // Then
        assertThat(client).isNotNull();
        assertThat(client).isInstanceOf(JavaHttpClient.class);
    }

    @Test
    void shouldCreateClientWithCustomConfiguration() {
        // Given
        JavaHttpClientProvider provider = new JavaHttpClientProvider();
        HttpClientConfig config =
                HttpClientConfig.builder()
                        .connectTimeout(Duration.ofSeconds(5))
                        .requestTimeout(Duration.ofSeconds(15))
                        .followRedirects(false)
                        .httpVersion(HttpClientConfig.HttpVersion.HTTP_1_1)
                        .build();

        // When
        HttpClient client = provider.create(config);

        // Then
        assertThat(client).isNotNull();
        assertThat(client).isInstanceOf(JavaHttpClient.class);
    }

    @Test
    void shouldHaveCorrectProviderName() {
        // Given
        JavaHttpClientProvider provider = new JavaHttpClientProvider();

        // When
        String name = provider.getName();

        // Then
        assertThat(name).isEqualTo("java");
    }

    @Test
    void shouldAlwaysBeAvailable() {
        // Given
        JavaHttpClientProvider provider = new JavaHttpClientProvider();

        // When
        boolean available = provider.isAvailable();

        // Then
        assertThat(available).isTrue();
    }

    @Test
    void shouldBeObtainableAsDefaultProvider() {
        // When
        HttpClientProvider defaultProvider = HttpClientProvider.getDefault();

        // Then
        assertThat(defaultProvider).isInstanceOf(JavaHttpClientProvider.class);
        assertThat(defaultProvider.getName()).isEqualTo("java");
    }

    @Test
    void shouldBeObtainableByName() {
        // When
        HttpClientProvider provider = HttpClientProvider.byName("java");

        // Then
        assertThat(provider).isInstanceOf(JavaHttpClientProvider.class);
        assertThat(provider.getName()).isEqualTo("java");
    }

    @Test
    void shouldSupportInterceptors() {
        // Given
        JavaHttpClientProvider provider = new JavaHttpClientProvider();
        HttpClient client = provider.create();

        RequestInterceptor requestInterceptor =
                request ->
                        HttpRequest.builder(request.method(), request.uri())
                                .headers(request.headers())
                                .body(request.body().orElse(null))
                                .contentType(request.contentType().orElse(null))
                                .build();

        ResponseInterceptor responseInterceptor = response -> response;

        // When
        client.addRequestInterceptor(requestInterceptor);
        client.addResponseInterceptor(responseInterceptor);

        // Then
        assertThat(client.getRequestInterceptors()).hasSize(1);
        assertThat(client.getResponseInterceptors()).hasSize(1);
    }
}
