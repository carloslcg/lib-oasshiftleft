package org.acme.openapi.generator.analyzer;

import static org.assertj.core.api.Assertions.assertThat;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.servers.Server;
import java.util.List;
import org.assertj.core.api.WithAssertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@DisplayName("VersioningDetector")
class VersioningDetectorTest implements WithAssertions {

    @Test
    @DisplayName("should return none when spec is null")
    void shouldReturnNoneWhenSpecIsNull() {
        VersioningPattern result = VersioningDetector.detect(null);

        assertThat(result.hasVersioning()).isFalse();
        assertThat(result.versionLocation()).isEqualTo(VersioningPattern.VersionLocation.NONE);
    }

    @Test
    @DisplayName("should return none when servers are null")
    void shouldReturnNoneWhenServersAreNull() {
        OpenAPI spec = new OpenAPI();

        VersioningPattern result = VersioningDetector.detect(spec);

        assertThat(result.hasVersioning()).isFalse();
    }

    @Test
    @DisplayName("should detect v1 versioning in URL path")
    void shouldDetectV1Versioning() {
        OpenAPI spec = createSpecWithServerUrl("https://api.example.com/v1");

        VersioningPattern result = VersioningDetector.detect(spec);

        assertThat(result.hasVersioning()).isTrue();
        assertThat(result.usesUrlPathVersioning()).isTrue();
        assertThat(result.version()).hasValue("v1");
    }

    @Test
    @DisplayName("should detect v2 versioning in URL path")
    void shouldDetectV2Versioning() {
        OpenAPI spec = createSpecWithServerUrl("https://api.example.com/v2");

        VersioningPattern result = VersioningDetector.detect(spec);

        assertThat(result.version()).hasValue("v2");
    }

    @Test
    @DisplayName("should detect semantic versioning like v2.1")
    void shouldDetectSemanticVersioning() {
        OpenAPI spec = createSpecWithServerUrl("https://api.example.com/v2.1");

        VersioningPattern result = VersioningDetector.detect(spec);

        assertThat(result.hasVersioning()).isTrue();
        assertThat(result.version()).hasValue("v2.1");
    }

    @Test
    @DisplayName("should detect version keyword like version1")
    void shouldDetectVersionKeyword() {
        OpenAPI spec = createSpecWithServerUrl("https://api.example.com/version1");

        VersioningPattern result = VersioningDetector.detect(spec);

        assertThat(result.hasVersioning()).isTrue();
        assertThat(result.version()).hasValue("version1");
    }

    @Test
    @DisplayName("should detect version with trailing slash")
    void shouldDetectVersionWithTrailingSlash() {
        OpenAPI spec = createSpecWithServerUrl("https://api.example.com/v1/");

        VersioningPattern result = VersioningDetector.detect(spec);

        assertThat(result.hasVersioning()).isTrue();
        assertThat(result.version()).hasValue("v1");
    }

    @Test
    @DisplayName("should detect version in middle of path")
    void shouldDetectVersionInMiddleOfPath() {
        OpenAPI spec = createSpecWithServerUrl("https://api.example.com/v1/api");

        VersioningPattern result = VersioningDetector.detect(spec);

        assertThat(result.hasVersioning()).isTrue();
        assertThat(result.version()).hasValue("v1");
    }

    @Test
    @DisplayName("should return none when no version pattern in URL")
    void shouldReturnNoneWhenNoVersionPattern() {
        OpenAPI spec = createSpecWithServerUrl("https://api.example.com/api");

        VersioningPattern result = VersioningDetector.detect(spec);

        assertThat(result.hasVersioning()).isFalse();
        assertThat(result.version()).isEmpty();
    }

    @Test
    @DisplayName("should detect version from first server with version")
    void shouldDetectVersionFromFirstServerWithVersion() {
        OpenAPI spec = new OpenAPI();
        spec.setServers(
                List.of(
                        new Server().url("https://api.example.com/api"),
                        new Server().url("https://api.example.com/v2"),
                        new Server().url("https://api.example.com/v3")));

        VersioningPattern result = VersioningDetector.detect(spec);

        assertThat(result.hasVersioning()).isTrue();
        assertThat(result.version()).hasValue("v2");
    }

    @Test
    @DisplayName("should use factory method none correctly")
    void shouldUseFactoryMethodNone() {
        VersioningPattern result = VersioningPattern.none();

        assertThat(result.hasVersioning()).isFalse();
        assertThat(result.versionLocation()).isEqualTo(VersioningPattern.VersionLocation.NONE);
        assertThat(result.version()).isEmpty();
    }

    @Test
    @DisplayName("should use factory method urlPath correctly")
    void shouldUseFactoryMethodUrlPath() {
        VersioningPattern result = VersioningPattern.urlPath("v1");

        assertThat(result.hasVersioning()).isTrue();
        assertThat(result.usesUrlPathVersioning()).isTrue();
        assertThat(result.version()).hasValue("v1");
    }

    // Helper methods

    private OpenAPI createSpecWithServerUrl(String url) {
        OpenAPI spec = new OpenAPI();
        Server server = new Server();
        server.setUrl(url);
        spec.addServersItem(server);
        return spec;
    }
}
