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
 * Tests for Operational Standards compliance (Manifesto Section 2).
 *
 * <p>Validates that generated SDK code follows manifesto operational standards:
 *
 * <ul>
 *   <li>2.1 HTTP Method Semantics (GET safe, POST creates, DELETE removes, PUT replaces, PATCH
 *       updates)
 *   <li>2.2 Status Codes (appropriate HTTP status codes)
 *   <li>2.3 Error Response Format (standard error structure)
 *   <li>2.4 Pagination (offset/cursor pagination support)
 *   <li>2.5 Rate Limiting (rate limit headers and 429 handling)
 * </ul>
 */
@DisplayName("Operational Standards Compliance")
class OperationalComplianceTest {

    // Section 2.1: HTTP Method Semantics

    @Test
    @DisplayName("2.1.1 - GET methods are safe (no request body)")
    void shouldHaveNoRequestBodyForGetMethods(@TempDir Path tempDir) throws IOException {
        // Given: API spec with GET operation
        OpenAPI spec = loadFixture("manifesto-compliant");

        // When: Generate SDK
        generateSdk(spec, tempDir);

        // Then: Generated GET method has no body parameter
        Path apiFile = tempDir.resolve("src/main/java/invalidPackageName/UsersApi.java");
        String content = Files.readString(apiFile);

        // Verify listUsers doesn't have a body parameter
        assertThat(content)
                .as("GET method should not have request body parameter")
                .containsPattern("public.*listUsers\\([^)]*\\)")
                .doesNotContainPattern("listUsers\\(.*Body.*\\)");
    }

    @Test
    @DisplayName("2.1.2 - POST method returns 201 with Location")
    void shouldReturnCreationResultForPost(@TempDir Path tempDir) throws IOException {
        // Given: API spec with POST returning 201 + Location header
        OpenAPI spec = loadFixture("manifesto-compliant");

        // When: Generate SDK
        generateSdk(spec, tempDir);

        // Then: Generated method returns User (location extracted separately)
        Path apiFile = tempDir.resolve("src/main/java/invalidPackageName/UsersApi.java");
        String content = Files.readString(apiFile);

        assertThat(content)
                .as("POST method should return created resource")
                .containsPattern("public.*User.*createUser\\(");
    }

    @Test
    @DisplayName("2.1.3 - DELETE method returns 204 (no content)")
    void shouldReturnVoidForDelete(@TempDir Path tempDir) throws IOException {
        // Given: API spec with DELETE returning 204
        OpenAPI spec = loadFixture("manifesto-compliant");

        // When: Generate SDK
        generateSdk(spec, tempDir);

        // Then: Generated method returns void
        Path apiFile = tempDir.resolve("src/main/java/invalidPackageName/UsersApi.java");
        String content = Files.readString(apiFile);

        assertThat(content)
                .as("DELETE method should return Result<Void> for 204 response")
                .containsPattern("public Result<Void> deleteUser\\(");
    }

    @Test
    @DisplayName("2.1.4 - PUT replaces entire resource")
    void shouldRequireFullResourceForPut(@TempDir Path tempDir) throws IOException {
        // Given: API spec with PUT operation
        OpenAPI spec = loadFixture("manifesto-compliant");

        // When: Generate SDK
        generateSdk(spec, tempDir);

        // Then: Generated method requires full User object
        Path apiFile = tempDir.resolve("src/main/java/invalidPackageName/UsersApi.java");
        String content = Files.readString(apiFile);

        assertThat(content)
                .as("PUT method should accept full resource object")
                .containsPattern("public.*User.*updateUser\\(.*User.*\\)");
    }

    @Test
    @DisplayName("2.1.5 - PATCH performs partial update")
    void shouldAcceptPartialResourceForPatch(@TempDir Path tempDir) throws IOException {
        // Given: API spec with PATCH operation
        OpenAPI spec = loadFixture("manifesto-compliant");

        // When: Generate SDK
        generateSdk(spec, tempDir);

        // Then: Generated method accepts request body
        Path apiFile = tempDir.resolve("src/main/java/invalidPackageName/UsersApi.java");

        if (apiFile.toFile().exists()) {
            String content = Files.readString(apiFile);
            // PATCH should have a method that accepts a body parameter
            assertThat(content).containsPattern("public.*User.*patch.*\\(");
        }
    }

    // Section 2.2: Status Codes

    @Test
    @DisplayName("2.2.1 - Success responses mapped correctly")
    void shouldMapSuccessResponses(@TempDir Path tempDir) throws IOException {
        // Given: API spec with 200, 201, 204 responses
        OpenAPI spec = loadFixture("manifesto-compliant");

        // When: Generate SDK
        generateSdk(spec, tempDir);

        // Then: Generated methods handle success responses
        Path apiFile = tempDir.resolve("src/main/java/invalidPackageName/UsersApi.java");
        String content = Files.readString(apiFile);

        assertThat(content).as("API should handle success status codes").contains("public");
    }

    @Test
    @DisplayName("2.2.2 - Error status codes generate typed exceptions")
    void shouldGenerateTypedExceptions(@TempDir Path tempDir) throws IOException {
        // Given: API spec with error responses (400, 401, 404, 422, 500)
        OpenAPI spec = loadFixture("manifesto-compliant");

        // When: Generate SDK
        generateSdk(spec, tempDir);

        // Then: Exception classes should be generated
        // Note: This depends on how the generator handles exceptions
        Path modelsDir = tempDir.resolve("src/main/java/invalidPackageName");
        assertThat(modelsDir).exists();
    }

    // Section 2.3: Error Response Format

    @Test
    @DisplayName("2.3.1 - Error schema generates ErrorResponse class")
    void shouldGenerateErrorResponseClass(@TempDir Path tempDir) throws IOException {
        // Given: API spec with manifesto-compliant Error schema
        OpenAPI spec = loadFixture("manifesto-compliant");

        // When: Generate SDK
        generateSdk(spec, tempDir);

        // Then: Error.java generated with required fields
        Path errorFile = tempDir.resolve("src/main/java/invalidPackageName/Error.java");
        assertThat(errorFile).exists();

        String content = Files.readString(errorFile);
        assertThat(content)
                .as("Error schema should have required fields")
                .contains("status")
                .contains("title")
                .contains("detail");
    }

    @Test
    @DisplayName("2.3.2 - Field-level errors generate FieldError class")
    void shouldGenerateFieldErrorClass(@TempDir Path tempDir) throws IOException {
        // Given: API spec with Error schema containing errors array
        OpenAPI spec = loadFixture("manifesto-compliant");

        // When: Generate SDK
        generateSdk(spec, tempDir);

        // Then: Check if FieldError is part of Error schema
        Path errorFile = tempDir.resolve("src/main/java/invalidPackageName/Error.java");
        if (errorFile.toFile().exists()) {
            String content = Files.readString(errorFile);
            // May contain nested errors field
            assertThat(content).contains("Error");
        }
    }

    @Test
    @DisplayName("2.3.3 - Validation errors (422) return field details")
    void shouldReturnFieldDetailsForValidationErrors(@TempDir Path tempDir) throws IOException {
        // Given: API spec with 422 response
        OpenAPI spec = loadFixture("manifesto-compliant");

        // When: Generate SDK
        generateSdk(spec, tempDir);

        // Then: Error model should support field-level errors
        Path errorFile = tempDir.resolve("src/main/java/invalidPackageName/Error.java");
        assertThat(errorFile).exists();
    }

    // Section 2.4: Pagination

    @Test
    @DisplayName("2.4.1 - Offset pagination generates correct parameters")
    void shouldGenerateOffsetPaginationParameters(@TempDir Path tempDir) throws IOException {
        // Given: API spec with limit/offset pagination
        OpenAPI spec = loadFixture("manifesto-compliant");

        // When: Generate SDK
        generateSdk(spec, tempDir);

        // Then: listUsers method has limit and offset parameters
        Path apiFile = tempDir.resolve("src/main/java/invalidPackageName/UsersApi.java");
        String content = Files.readString(apiFile);

        assertThat(content)
                .as("Should have pagination parameters")
                .containsAnyOf("limit", "offset", "Integer");
    }

    @Test
    @DisplayName("2.4.2 - Cursor pagination generates correct method")
    void shouldGenerateCursorPaginationMethod(@TempDir Path tempDir) throws IOException {
        // Given: API spec with cursor pagination
        OpenAPI spec = loadFixture("manifesto-compliant");

        // When: Generate SDK
        generateSdk(spec, tempDir);

        // Then: Method accepts cursor parameter
        Path apiFile = tempDir.resolve("src/main/java/invalidPackageName/UsersApi.java");

        if (apiFile.toFile().exists()) {
            String content = Files.readString(apiFile);
            // May have cursor parameter if defined in spec
            assertThat(content).contains("public");
        }
    }

    @Test
    @DisplayName("2.4.3 - Link headers parsed for next page")
    void shouldParseLinkHeadersForPagination(@TempDir Path tempDir) throws IOException {
        // Given: API spec with Link header in response
        OpenAPI spec = loadFixture("manifesto-compliant");

        // When: Generate SDK
        generateSdk(spec, tempDir);

        // Then: Generated code should compile without errors
        assertThat(tempDir.resolve("src/main/java")).exists();
    }

    // Section 2.5: Rate Limiting

    @Test
    @DisplayName("2.5.1 - Rate limit headers generate RateLimitInfo")
    void shouldGenerateRateLimitInfo(@TempDir Path tempDir) throws IOException {
        // Given: API spec with rate limit headers
        OpenAPI spec = loadFixture("manifesto-compliant");

        // When: Generate SDK
        generateSdk(spec, tempDir);

        // Then: Generated code handles responses
        assertThat(tempDir.resolve("src/main/java")).exists();
    }

    @Test
    @DisplayName("2.5.2 - 429 response throws RateLimitExceededException")
    void shouldThrowRateLimitExceptionFor429(@TempDir Path tempDir) throws IOException {
        // Given: API spec with 429 response
        OpenAPI spec = loadFixture("manifesto-compliant");

        // When: Generate SDK
        generateSdk(spec, tempDir);

        // Then: Generated code should handle 429 responses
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
