package org.acme.openapi.generator.templates;

import java.io.IOException;
import java.nio.file.Path;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/**
 * Integration tests for the API client template (api.mustache).
 *
 * <p>This test validates that the generated API client classes match the expected fixture files. It
 * tests the API client generation for different OpenAPI specifications.
 *
 * <p>Fixture files are located in: {@code
 * src/test/resources/fixtures/{spec-name}/manifesto-java/api/}
 *
 * <p>Note: Fixtures have been regenerated to match the current template that returns
 * Result&lt;T&gt; types instead of throwing exceptions. The ResultTypeIntegrationTest provides
 * additional validation of the Result-based API generation.
 */
class ApiClientTemplateTest implements TemplateTest {

    @Override
    public TemplateType templateToTest() {
        return TemplateType.API_CLIENT;
    }

    /**
     * Test that the API client template generates correct code for various OpenAPI specs.
     *
     * @param specFile the OpenAPI spec file name (without .yaml extension)
     * @param expectedFile the expected output file name (e.g., "DefaultApi.java")
     * @param tempDirectory temporary directory for code generation
     * @throws IOException if file operations fail
     */
    @ParameterizedTest
    @CsvSource({"petstore-simple, PetsApi.java", "minimal-api, DefaultApi.java"})
    void shouldGenerateCorrectApiClass(
            String specFile, String expectedFile, @TempDir Path tempDirectory) throws IOException {
        executeTest(specFile, expectedFile, tempDirectory);
    }
}
