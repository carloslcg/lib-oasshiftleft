package org.acme.openapi.generator.templates;

import java.io.IOException;
import java.nio.file.Path;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/**
 * Tests for the model documentation template (model_doc.mustache).
 *
 * <p>This test validates that the generated model documentation (Markdown) matches the expected
 * fixture files. It tests the documentation generation for different OpenAPI schema definitions.
 *
 * <p>Fixture files are located in: {@code
 * src/test/resources/fixtures/{spec-name}/manifesto-java/docs/}
 */
class ModelDocTemplateTest implements TemplateTest {

    @Override
    public TemplateType templateToTest() {
        return TemplateType.MODEL_DOC;
    }

    /**
     * Test that the model documentation template generates correct Markdown for various schemas.
     *
     * @param specFile the OpenAPI spec file name (without .yaml extension)
     * @param expectedFile the expected output file name (e.g., "Pet.md")
     * @param tempDirectory temporary directory for code generation
     * @throws IOException if file operations fail
     */
    @ParameterizedTest
    @CsvSource({
        "petstore-simple, Pet.md",
        "petstore-simple, Error.md",
        "minimal-api, HealthStatus.md"
    })
    void shouldGenerateCorrectModelDocumentation(
            String specFile, String expectedFile, @TempDir Path tempDirectory) throws IOException {
        executeTest(specFile, expectedFile, tempDirectory);
    }
}
