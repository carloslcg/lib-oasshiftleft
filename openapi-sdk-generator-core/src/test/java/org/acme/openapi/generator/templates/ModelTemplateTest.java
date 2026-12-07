package org.acme.openapi.generator.templates;

import java.io.IOException;
import java.nio.file.Path;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/**
 * Integration tests for the model/POJO template (pojo.mustache).
 *
 * <p>This test validates that the generated model classes (Java records) match the expected fixture
 * files. It tests the model generation for different OpenAPI schema definitions.
 *
 * <p>Fixture files are located in: {@code
 * src/test/resources/fixtures/{spec-name}/manifesto-java/model/}
 */
class ModelTemplateTest implements TemplateTest {

    @Override
    public TemplateType templateToTest() {
        return TemplateType.POJO;
    }

    /**
     * Test that the POJO template generates correct Java records for various schemas.
     *
     * @param specFile the OpenAPI spec file name (without .yaml extension)
     * @param expectedFile the expected output file name (e.g., "Pet.java")
     * @param tempDirectory temporary directory for code generation
     * @throws IOException if file operations fail
     */
    @ParameterizedTest
    @CsvSource({
        "petstore-simple, Pet.java",
        "petstore-simple, Error.java",
        "minimal-api, HealthStatus.java"
    })
    void shouldGenerateCorrectModelClass(
            String specFile, String expectedFile, @TempDir Path tempDirectory) throws IOException {
        executeTest(specFile, expectedFile, tempDirectory);
    }
}
