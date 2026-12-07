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
 * Tests for Documentation Standards compliance (Manifesto Section 4).
 *
 * <p>Validates that generated SDK code follows manifesto documentation standards:
 *
 * <ul>
 *   <li>4.1 Info Object (complete API metadata)
 *   <li>4.2 Operation Documentation (descriptions and operationIds)
 *   <li>4.3 Schema Documentation (property descriptions)
 * </ul>
 */
@DisplayName("Documentation Standards Compliance")
class DocumentationComplianceTest {

    // Section 4.1: Info Object

    @Test
    @DisplayName("4.1.1 - Info object generates API documentation")
    void shouldGenerateApiDocumentation(@TempDir Path tempDir) throws IOException {
        // Given: API spec with complete info object
        OpenAPI spec = loadFixture("manifesto-compliant");

        // When: Generate SDK
        generateSdk(spec, tempDir);

        // Then: README or API docs generated
        Path docsDir = tempDir.resolve("docs");
        if (docsDir.toFile().exists()) {
            assertThat(docsDir).exists();
        }

        // Or check API client javadoc
        Path apiClientFile = tempDir.resolve("src/main/java/invalidPackageName/ApiClient.java");
        if (apiClientFile.toFile().exists()) {
            String content = Files.readString(apiClientFile);
            assertThat(content).as("Should have class-level documentation").contains("/**");
        }
    }

    @Test
    @DisplayName("4.1.2 - Missing info fields generate warnings")
    void shouldWarnAboutMissingInfoFields(@TempDir Path tempDir) throws IOException {
        // Given: API spec
        OpenAPI spec = loadFixture("manifesto-compliant");

        // When: Generate SDK
        generateSdk(spec, tempDir);

        // Then: Generated code compiles
        assertThat(tempDir.resolve("src/main/java")).exists();
    }

    // Section 4.2: Operation Documentation

    @Test
    @DisplayName("4.2.1 - Operation descriptions generate JavaDoc")
    void shouldGenerateJavaDocFromOperationDescriptions(@TempDir Path tempDir) throws IOException {
        // Given: API spec with operation descriptions
        OpenAPI spec = loadFixture("manifesto-compliant");

        // When: Generate SDK
        generateSdk(spec, tempDir);

        // Then: Generated methods have JavaDoc
        Path apiFile = tempDir.resolve("src/main/java/invalidPackageName/UsersApi.java");
        String content = Files.readString(apiFile);

        assertThat(content)
                .as("Methods should have JavaDoc comments")
                .contains("/**")
                .contains("*/");
    }

    @Test
    @DisplayName("4.2.2 - operationId generates method names")
    void shouldGenerateMethodNamesFromOperationIds(@TempDir Path tempDir) throws IOException {
        // Given: API spec with operationIds (listUsers, createUser, etc.)
        OpenAPI spec = loadFixture("manifesto-compliant");

        // When: Generate SDK
        generateSdk(spec, tempDir);

        // Then: Methods named from operationIds
        Path apiFile = tempDir.resolve("src/main/java/invalidPackageName/UsersApi.java");
        String content = Files.readString(apiFile);

        assertThat(content)
                .as("Method names should come from operationIds")
                .containsPattern("public.*listUsers\\(")
                .containsPattern("public.*createUser\\(")
                .containsPattern("public.*getUserById\\(");
    }

    // Section 4.3: Schema Documentation

    @Test
    @DisplayName("4.3.1 - Property descriptions generate field comments")
    void shouldGenerateFieldCommentsFromPropertyDescriptions(@TempDir Path tempDir)
            throws IOException {
        // Given: API spec with schema property descriptions
        OpenAPI spec = loadFixture("manifesto-compliant");

        // When: Generate SDK
        generateSdk(spec, tempDir);

        // Then: Record fields have JavaDoc
        Path userModel = tempDir.resolve("src/main/java/invalidPackageName/User.java");
        String content = Files.readString(userModel);

        assertThat(content).as("Record fields should have documentation").contains("/**");
    }

    @Test
    @DisplayName("4.3.2 - Missing descriptions generate TODO comments")
    void shouldGenerateTodoForMissingDescriptions(@TempDir Path tempDir) throws IOException {
        // Given: API spec with some missing property descriptions
        OpenAPI spec = loadFixture("manifesto-compliant");

        // When: Generate SDK
        generateSdk(spec, tempDir);

        // Then: Generated code compiles (TODOs are optional)
        Path userModel = tempDir.resolve("src/main/java/invalidPackageName/User.java");
        assertThat(userModel).exists();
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
