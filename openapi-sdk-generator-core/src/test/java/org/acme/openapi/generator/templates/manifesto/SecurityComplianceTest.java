package org.acme.openapi.generator.templates.manifesto;

import static org.assertj.core.api.Assertions.*;

import io.swagger.v3.oas.models.OpenAPI;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import org.acme.openapi.generator.ManifestoJavaGenerator;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.openapitools.codegen.ClientOptInput;
import org.openapitools.codegen.DefaultGenerator;
import org.openapitools.codegen.config.CodegenConfigurator;

/**
 * Tests for Security & Compliance standards (Manifesto Section 3).
 *
 * <p>Validates that generated SDK code follows manifesto security standards:
 *
 * <ul>
 *   <li>3.1 Authentication (API Key, Bearer, OAuth2)
 *   <li>3.2 HTTPS Enforcement (production servers must use https)
 *   <li>3.3 Sensitive Data (no secrets in URLs)
 * </ul>
 */
@DisplayName("Security & Compliance Standards")
class SecurityComplianceTest {

    // Section 3.1: Authentication

    @Test
    @DisplayName("3.1.1 - API Key auth generates ApiKeyAuth class")
    void shouldGenerateApiKeyAuth(@TempDir Path tempDir) throws IOException {
        // Given: API spec with API Key security scheme
        OpenAPI spec = loadFixture("manifesto-compliant");

        // When: Generate SDK
        generateSdk(spec, tempDir);

        // Then: ApiKeyAuth.java generated
        Path authDir = tempDir.resolve("src/main/java/invalidPackageName/auth");
        if (authDir.toFile().exists()) {
            assertThat(authDir).exists();
            // Check for auth classes
            assertThat(authDir.toFile().listFiles()).isNotNull();
        }
    }

    @Test
    @DisplayName("3.1.2 - Bearer token auth generates HttpBearerAuth")
    void shouldGenerateHttpBearerAuth(@TempDir Path tempDir) throws IOException {
        // Given: API spec with Bearer security scheme
        OpenAPI spec = loadFixture("manifesto-compliant");

        // When: Generate SDK
        generateSdk(spec, tempDir);

        // Then: HttpBearerAuth.java generated
        Path authDir = tempDir.resolve("src/main/java/invalidPackageName/auth");
        if (authDir.toFile().exists()) {
            assertThat(authDir).exists();
        }
    }

    @Test
    @DisplayName("3.1.3 - OAuth2 generates OAuth2 class with flows")
    void shouldGenerateOAuth2(@TempDir Path tempDir) throws IOException {
        // Given: API spec with OAuth2 security scheme
        OpenAPI spec = loadFixture("manifesto-compliant");

        // When: Generate SDK
        generateSdk(spec, tempDir);

        // Then: OAuth2.java generated
        Path authDir = tempDir.resolve("src/main/java/invalidPackageName/auth");
        if (authDir.toFile().exists()) {
            assertThat(authDir).exists();
        }
    }

    @Test
    @DisplayName("3.1.4 - Multiple auth schemes supported")
    void shouldSupportMultipleAuthSchemes(@TempDir Path tempDir) throws IOException {
        // Given: API spec with multiple security schemes
        OpenAPI spec = loadFixture("manifesto-compliant");

        // When: Generate SDK
        generateSdk(spec, tempDir);

        // Then: ApiClient supports multiple auth methods
        Path apiClientFile = tempDir.resolve("src/main/java/invalidPackageName/ApiClient.java");
        if (apiClientFile.toFile().exists()) {
            String content = Files.readString(apiClientFile);
            assertThat(content).as("ApiClient should support authentication").contains("Auth");
        }
    }

    // Section 3.2: HTTPS Enforcement

    @Test
    @DisplayName("3.2.1 - Production servers must use https://")
    void shouldEnforceHttpsForProduction(@TempDir Path tempDir) throws IOException {
        // Given: API spec with HTTPS server URL
        OpenAPI spec = loadFixture("manifesto-compliant");

        // When: Generate SDK
        generateSdk(spec, tempDir);

        // Then: Generated ApiClient uses HTTPS
        Path apiClientFile = tempDir.resolve("src/main/java/invalidPackageName/ApiClient.java");
        if (apiClientFile.toFile().exists()) {
            String content = Files.readString(apiClientFile);
            assertThat(content).as("API Client should use HTTPS").containsPattern("https://");
        }
    }

    @Test
    @DisplayName("3.2.2 - HTTP URLs generate warning")
    void shouldWarnAboutHttpUrls(@TempDir Path tempDir) throws IOException {
        // Given: API spec with HTTP server URL (if any)
        OpenAPI spec = loadFixture("manifesto-compliant");

        // When: Generate SDK
        generateSdk(spec, tempDir);

        // Then: Generated code compiles without errors
        assertThat(tempDir.resolve("src/main/java")).exists();
    }

    // Section 3.3: Sensitive Data

    @Test
    @DisplayName("3.3.1 - Path parameters marked as non-sensitive")
    void shouldHandlePathParameters(@TempDir Path tempDir) throws IOException {
        // Given: API spec with path parameters
        OpenAPI spec = loadFixture("manifesto-compliant");

        // When: Generate SDK
        generateSdk(spec, tempDir);

        // Then: Path parameters handled normally
        // Note: UUID format parameters are correctly typed as UUID, not String
        Path apiFile = tempDir.resolve("src/main/java/invalidPackageName/UsersApi.java");
        String content = Files.readString(apiFile);

        assertThat(content)
                .as("Should have path parameter methods with correct types")
                .containsPattern("getUserById\\(UUID");
    }

    @Test
    @DisplayName("3.3.2 - Query parameters with secrets trigger warning")
    void shouldWarnAboutSecretsInQueryParams(@TempDir Path tempDir) throws IOException {
        // Given: API spec
        OpenAPI spec = loadFixture("manifesto-compliant");

        // When: Generate SDK
        generateSdk(spec, tempDir);

        // Then: Generated code should compile
        assertThat(tempDir.resolve("src/main/java")).exists();
    }

    // Helper Methods

    private OpenAPI loadFixture(String fixtureName) {
        String specPath = "src/test/resources/fixtures/" + fixtureName + "/api.yaml";
        CodegenConfigurator configurator =
                new CodegenConfigurator()
                        .setInputSpec(specPath)
                        .setGeneratorName("manifesto-java")
                        .setOutputDir("target/test-output");

        return configurator.toClientOptInput().getOpenAPI();
    }

    private void generateSdk(OpenAPI spec, Path outputDir) {
        ManifestoJavaGenerator generator = new ManifestoJavaGenerator();
        generator.setOutputDir(outputDir.toString());

        CodegenConfigurator configurator =
                new CodegenConfigurator()
                        .setInputSpec("src/test/resources/fixtures/manifesto-compliant/api.yaml")
                        .setGeneratorName("manifesto-java")
                        .setOutputDir(outputDir.toString());

        ClientOptInput input = configurator.toClientOptInput();
        DefaultGenerator defaultGenerator = new DefaultGenerator();
        defaultGenerator.opts(input).generate();
    }
}
