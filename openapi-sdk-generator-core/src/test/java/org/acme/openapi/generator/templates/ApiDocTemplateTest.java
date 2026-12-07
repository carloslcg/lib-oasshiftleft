package org.acme.openapi.generator.templates;

import java.io.IOException;
import java.nio.file.Path;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/**
 * Tests for the API documentation template (api_doc.mustache).
 *
 * <p>This test validates that the generated API documentation (Markdown) matches the expected
 * fixture files. It tests the documentation generation for different OpenAPI specifications.
 *
 * <p>Fixture files are located in: {@code
 * src/test/resources/fixtures/{spec-name}/manifesto-java/docs/}
 */
class ApiDocTemplateTest implements TemplateTest {

    @Override
    public TemplateType templateToTest() {
        return TemplateType.API_DOC;
    }

    /**
     * Test that the API documentation template generates correct Markdown for various OpenAPI
     * specs.
     *
     * @param specFile the OpenAPI spec file name (without .yaml extension)
     * @param expectedFile the expected output file name (e.g., "PetsApi.md")
     * @param tempDirectory temporary directory for code generation
     * @throws IOException if file operations fail
     */
    @ParameterizedTest
    @CsvSource({"petstore-simple, PetsApi.md", "minimal-api, DefaultApi.md"})
    void shouldGenerateCorrectApiDocumentation(
            String specFile, String expectedFile, @TempDir Path tempDirectory) throws IOException {
        executeTest(specFile, expectedFile, tempDirectory);
    }
}
