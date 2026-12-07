package org.acme.openapi.runtime.http;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;
import org.assertj.core.api.WithAssertions;
import org.junit.jupiter.api.Test;

/**
 * Tests for HttpClientConfig.
 *
 * <p>Validates configuration building and default values.
 */
class HttpClientConfigTest implements WithAssertions {

    @Test
    void shouldCreateDefaultConfiguration() {
        // When
        HttpClientConfig config = HttpClientConfig.defaults();

        // Then
        assertThat(config.connectTimeout()).isEqualTo(Duration.ofSeconds(10));
        assertThat(config.requestTimeout()).isEqualTo(Duration.ofSeconds(30));
        assertThat(config.followRedirects()).isTrue();
        assertThat(config.httpVersion()).isEqualTo(HttpClientConfig.HttpVersion.HTTP_2);
    }

    @Test
    void shouldBuildCustomConfiguration() {
        // Given
        Duration connectTimeout = Duration.ofSeconds(5);
        Duration requestTimeout = Duration.ofSeconds(15);

        // When
        HttpClientConfig config =
                HttpClientConfig.builder()
                        .connectTimeout(connectTimeout)
                        .requestTimeout(requestTimeout)
                        .followRedirects(false)
                        .httpVersion(HttpClientConfig.HttpVersion.HTTP_1_1)
                        .build();

        // Then
        assertThat(config.connectTimeout()).isEqualTo(connectTimeout);
        assertThat(config.requestTimeout()).isEqualTo(requestTimeout);
        assertThat(config.followRedirects()).isFalse();
        assertThat(config.httpVersion()).isEqualTo(HttpClientConfig.HttpVersion.HTTP_1_1);
    }

    @Test
    void shouldUseDefaultsWhenNotSpecified() {
        // When
        HttpClientConfig config = HttpClientConfig.builder().build();

        // Then
        assertThat(config.connectTimeout()).isEqualTo(Duration.ofSeconds(10));
        assertThat(config.requestTimeout()).isEqualTo(Duration.ofSeconds(30));
        assertThat(config.followRedirects()).isTrue();
        assertThat(config.httpVersion()).isEqualTo(HttpClientConfig.HttpVersion.HTTP_2);
    }

    @Test
    void shouldAllowPartialConfiguration() {
        // When
        HttpClientConfig config =
                HttpClientConfig.builder()
                        .connectTimeout(Duration.ofSeconds(20))
                        .followRedirects(false)
                        .build();

        // Then - custom values
        assertThat(config.connectTimeout()).isEqualTo(Duration.ofSeconds(20));
        assertThat(config.followRedirects()).isFalse();

        // Then - default values
        assertThat(config.requestTimeout()).isEqualTo(Duration.ofSeconds(30));
        assertThat(config.httpVersion()).isEqualTo(HttpClientConfig.HttpVersion.HTTP_2);
    }

    @Test
    void shouldSupportBothHttpVersions() {
        // When - HTTP/1.1
        HttpClientConfig config1 =
                HttpClientConfig.builder()
                        .httpVersion(HttpClientConfig.HttpVersion.HTTP_1_1)
                        .build();

        // Then
        assertThat(config1.httpVersion()).isEqualTo(HttpClientConfig.HttpVersion.HTTP_1_1);

        // When - HTTP/2
        HttpClientConfig config2 =
                HttpClientConfig.builder().httpVersion(HttpClientConfig.HttpVersion.HTTP_2).build();

        // Then
        assertThat(config2.httpVersion()).isEqualTo(HttpClientConfig.HttpVersion.HTTP_2);
    }

    @Test
    void shouldBeImmutableRecord() {
        // Given
        HttpClientConfig config = HttpClientConfig.defaults();

        // Then - verify it's a record with all fields
        assertThat(config).hasFieldOrProperty("connectTimeout");
        assertThat(config).hasFieldOrProperty("requestTimeout");
        assertThat(config).hasFieldOrProperty("followRedirects");
        assertThat(config).hasFieldOrProperty("httpVersion");
    }
}
