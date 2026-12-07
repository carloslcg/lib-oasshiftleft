package org.acme.openapi.generator.templates;

import java.io.IOException;
import java.nio.file.Path;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/**
 * Tests for the API test template (api_test.mustache).
 *
 * <p>This test validates that the generated API test stubs match the expected fixture files. It
 * tests the test generation for different OpenAPI specifications.
 *
 * <p>Fixture files are located in: {@code
 * src/test/resources/fixtures/{spec-name}/manifesto-java/test/invalidPackageName/}
 */
class ApiTestTemplateTest implements TemplateTest {

    @Override
    public TemplateType templateToTest() {
        return TemplateType.API_TEST;
    }

    /**
     * Test that the API test template generates correct test stubs for various OpenAPI specs.
     *
     * @param specFile the OpenAPI spec file name (without .yaml extension)
     * @param expectedFile the expected output file name (e.g., "PetsApiTest.java")
     * @param tempDirectory temporary directory for code generation
     * @throws IOException if file operations fail
     */
    @ParameterizedTest
    @CsvSource({"petstore-simple, PetsApiTest.java", "minimal-api, DefaultApiTest.java"})
    void shouldGenerateCorrectApiTest(
            String specFile, String expectedFile, @TempDir Path tempDirectory) throws IOException {
        executeTest(specFile, expectedFile, tempDirectory);
    }
}
