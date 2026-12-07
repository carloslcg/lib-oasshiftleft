package org.acme.openapi.runtime.http;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.assertj.core.api.WithAssertions;
import org.junit.jupiter.api.Test;

/**
 * Tests for HttpClientProvider SPI.
 *
 * <p>Validates provider selection, availability checking, and fallback behavior.
 */
class HttpClientProviderTest implements WithAssertions {

    @Test
    void shouldGetDefaultProvider() {
        // When
        HttpClientProvider provider = HttpClientProvider.getDefault();

        // Then
        assertThat(provider).isNotNull();
        assertThat(provider).isInstanceOf(JavaHttpClientProvider.class);
        assertThat(provider.getName()).isEqualTo("java");
        assertThat(provider.isAvailable()).isTrue();
    }

    @Test
    void shouldGetProviderByName_Java() {
        // When
        HttpClientProvider provider = HttpClientProvider.byName("java");

        // Then
        assertThat(provider).isInstanceOf(JavaHttpClientProvider.class);
        assertThat(provider.isAvailable()).isTrue();
    }

    @Test
    void shouldGetProviderByName_CaseInsensitive() {
        // When
        HttpClientProvider provider1 = HttpClientProvider.byName("JAVA");
        HttpClientProvider provider2 = HttpClientProvider.byName("Java");
        HttpClientProvider provider3 = HttpClientProvider.byName("java");

        // Then
        assertThat(provider1.getName()).isEqualTo("java");
        assertThat(provider2.getName()).isEqualTo("java");
        assertThat(provider3.getName()).isEqualTo("java");
    }

    @Test
    void shouldGetProviderByName_OkHttp() {
        // When
        HttpClientProvider provider = HttpClientProvider.byName("okhttp");

        // Then
        assertThat(provider).isInstanceOf(OkHttpClientProvider.class);
        assertThat(provider.getName()).isEqualTo("okhttp");
        // Note: isAvailable() depends on whether OkHttp is on classpath (optional dependency)
    }

    @Test
    void shouldGetProviderByName_Apache() {
        // When
        HttpClientProvider provider = HttpClientProvider.byName("apache");

        // Then
        assertThat(provider).isInstanceOf(ApacheHttpClientProvider.class);
        assertThat(provider.getName()).isEqualTo("apache");
        // Note: isAvailable() depends on whether Apache HttpClient is on classpath (optional
        // dependency)
    }

    @Test
    void shouldThrowExceptionForUnknownProvider() {
        // When/Then
        assertThatThrownBy(() -> HttpClientProvider.byName("unknown"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Unknown HTTP client provider: unknown")
                .hasMessageContaining("Supported: java, okhttp, apache");
    }

    @Test
    void shouldThrowExceptionWhenOkHttpNotAvailable() {
        // Given
        OkHttpClientProvider provider = new OkHttpClientProvider();

        // When/Then - only if OkHttp is NOT on classpath
        if (!provider.isAvailable()) {
            assertThatThrownBy(() -> provider.create())
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessageContaining("OkHttp not found on classpath");
        }
    }

    @Test
    void shouldThrowExceptionWhenApacheHttpClientNotAvailable() {
        // Given
        ApacheHttpClientProvider provider = new ApacheHttpClientProvider();

        // When/Then - only if Apache HttpClient is NOT on classpath
        if (!provider.isAvailable()) {
            assertThatThrownBy(() -> provider.create())
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessageContaining("Apache HttpClient not found on classpath");
        }
    }

    @Test
    void shouldCreateClientsWithDefaultConfiguration() {
        // Given
        HttpClientProvider javaProvider = HttpClientProvider.byName("java");

        // When
        HttpClient javaClient = javaProvider.create();

        // Then
        assertThat(javaClient).isNotNull();

        // Test OkHttp if available
        OkHttpClientProvider okHttpProvider = new OkHttpClientProvider();
        if (okHttpProvider.isAvailable()) {
            HttpClient okHttpClient = okHttpProvider.create();
            assertThat(okHttpClient).isNotNull();
        }

        // Test Apache if available
        ApacheHttpClientProvider apacheProvider = new ApacheHttpClientProvider();
        if (apacheProvider.isAvailable()) {
            HttpClient apacheClient = apacheProvider.create();
            assertThat(apacheClient).isNotNull();
        }
    }

    @Test
    void shouldCreateClientsWithCustomConfiguration() {
        // Given
        HttpClientConfig config =
                HttpClientConfig.builder()
                        .connectTimeout(java.time.Duration.ofSeconds(5))
                        .requestTimeout(java.time.Duration.ofSeconds(15))
                        .followRedirects(false)
                        .httpVersion(HttpClientConfig.HttpVersion.HTTP_1_1)
                        .build();

        // When/Then - Java HttpClient
        HttpClientProvider javaProvider = HttpClientProvider.byName("java");
        HttpClient javaClient = javaProvider.create(config);
        assertThat(javaClient).isNotNull();

        // When/Then - OkHttp if available
        OkHttpClientProvider okHttpProvider = new OkHttpClientProvider();
        if (okHttpProvider.isAvailable()) {
            HttpClient okHttpClient = okHttpProvider.create(config);
            assertThat(okHttpClient).isNotNull();
        }

        // When/Then - Apache if available
        ApacheHttpClientProvider apacheProvider = new ApacheHttpClientProvider();
        if (apacheProvider.isAvailable()) {
            HttpClient apacheClient = apacheProvider.create(config);
            assertThat(apacheClient).isNotNull();
        }
    }
}
