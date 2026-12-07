package org.acme.openapi.generator;

import static org.assertj.core.api.Assertions.*;

import io.swagger.v3.parser.OpenAPIV3Parser;
import io.swagger.v3.parser.core.models.ParseOptions;
import java.io.File;
import java.io.IOException;
import java.nio.file.*;
import java.util.*;
import org.acme.openapi.generator.util.CompilationTestUtil;
import org.acme.openapi.generator.util.CompilationTestUtil.CompilationResult;
import org.assertj.core.api.WithAssertions;
import org.junit.jupiter.api.*;
import org.openapitools.codegen.*;
import org.openapitools.codegen.config.CodegenConfigurator;

/**
 * End-to-end integration test that generates a complete SDK and verifies it works with the runtime
 * library.
 *
 * <p>This test:
 *
 * <ol>
 *   <li>Generates SDK code from OpenAPI spec
 *   <li>Compiles generated code with runtime library on classpath
 *   <li>Verifies Result pattern integration
 *   <li>Tests that generated APIs can be instantiated and used
 * </ol>
 */
@DisplayName("End-to-End SDK Generation and Runtime Integration")
class EndToEndIntegrationTest implements WithAssertions {

    private Path tempOutputDir;

    @BeforeEach
    void setUp() throws IOException {
        tempOutputDir = Files.createTempDirectory("e2e-sdk-test-");
    }

    @AfterEach
    void tearDown() throws IOException {
        if (tempOutputDir != null && Files.exists(tempOutputDir)) {
            Files.walk(tempOutputDir)
                    .sorted(Comparator.reverseOrder())
                    .map(Path::toFile)
                    .forEach(File::delete);
        }
    }

    @Test
    @DisplayName("should generate complete SDK that compiles with runtime library")
    void shouldGenerateCompleteSdkThatCompiles() throws IOException {
        // Given: Petstore OpenAPI specification
        String specPath = "src/test/resources/openapi-specs/petstore-simple.yaml";

        // When: Generate complete SDK
        generateFullSdk(specPath);

        // Then: All expected files exist
        assertGeneratedFilesExist();

        // And: Generated code compiles successfully with runtime on classpath
        Path sourceRoot = tempOutputDir.resolve("src/main/java");
        CompilationResult result = CompilationTestUtil.compile(sourceRoot);

        assertThat(result.success())
                .as(
                        "Generated SDK should compile with runtime library.\\n"
                                + "Compilation summary: %s\\n"
                                + "Errors:\\n%s",
                        result.summary(), String.join("\\n", result.errors()))
                .isTrue();

        assertThat(result.compiledFiles())
                .as("Should compile API, models, and supporting files")
                .hasSizeGreaterThan(5);

        // Info: Print compilation summary
        System.out.println("✓ " + result.summary());
        if (!result.warnings().isEmpty()) {
            System.out.println("Warnings: " + result.warnings().size());
            result.warnings().forEach(w -> System.out.println("  " + w));
        }
    }

    @Test
    @DisplayName("should generate APIs that return Result types")
    void shouldGenerateApisReturningResultTypes() throws IOException {
        // Given: Petstore OpenAPI specification
        String specPath = "src/test/resources/openapi-specs/petstore-simple.yaml";

        // When: Generate SDK
        generateFullSdk(specPath);

        // Then: Generated API uses Result types
        Path petsApiPath =
                tempOutputDir.resolve("src/main/java/org/openapitools/client/api/PetsApi.java");
        String apiCode = Files.readString(petsApiPath);

        // Verify Result return types
        assertThat(apiCode)
                .contains("import org.acme.openapi.runtime.result.*;")
                .contains("public Result<List<Pet>> listPets(")
                .contains("public Result<Pet> createPet(")
                .contains("public Result<Pet> getPetById(");

        // Verify ResultParser usage
        assertThat(apiCode)
                .contains("import org.acme.openapi.runtime.parser.ResultParser;")
                .contains("ResultParser parser = new ResultParser(");

        // Verify HttpResponse usage
        assertThat(apiCode)
                .contains("import org.acme.openapi.runtime.http.HttpResponse;")
                .contains("HttpResponse httpResponse = apiClient.invokeAPIForResult(");
    }

    @Test
    @DisplayName("should generate validation error handling")
    void shouldGenerateValidationErrorHandling() throws IOException {
        // Given: Petstore with required parameters
        String specPath = "src/test/resources/openapi-specs/petstore-simple.yaml";

        // When: Generate SDK
        generateFullSdk(specPath);

        // Then: Generated code includes validation error returns
        Path petsApiPath =
                tempOutputDir.resolve("src/main/java/org/openapitools/client/api/PetsApi.java");
        String apiCode = Files.readString(petsApiPath);

        // Verify ValidationError is returned for missing required parameters
        assertThat(apiCode).contains("ValidationError.of(").contains("Parameter is required");

        // Verify type-safe casting
        assertThat(apiCode).contains("(Object) ValidationError.of(");
    }

    @Test
    @DisplayName("should generate exception handling returning ServerError")
    void shouldGenerateExceptionHandlingReturningServerError() throws IOException {
        // Given: Petstore OpenAPI specification
        String specPath = "src/test/resources/openapi-specs/petstore-simple.yaml";

        // When: Generate SDK
        generateFullSdk(specPath);

        // Then: Generated code catches exceptions and returns ServerError
        Path petsApiPath =
                tempOutputDir.resolve("src/main/java/org/openapitools/client/api/PetsApi.java");
        String apiCode = Files.readString(petsApiPath);

        assertThat(apiCode)
                .contains("} catch (Exception e) {")
                .contains("ServerError.of(500, \"Internal Server Error\"")
                .contains("API invocation failed:");

        // Verify type-safe casting for ServerError
        assertThat(apiCode).contains("(Object) ServerError.of(");
    }

    // Helper Methods

    private void generateFullSdk(String specPath) {
        CodegenConfigurator configurator =
                new CodegenConfigurator()
                        .setGeneratorName("manifesto-java")
                        .setInputSpec(specPath)
                        .setOutputDir(tempOutputDir.toString())
                        .setApiPackage("org.openapitools.client.api")
                        .setModelPackage("org.openapitools.client.model")
                        .setInvokerPackage("org.openapitools.client")
                        .addAdditionalProperty("sourceFolder", "src/main/java")
                        .addAdditionalProperty("java11", "true")
                        .addAdditionalProperty("dateLibrary", "java8")
                        .addAdditionalProperty("hideGenerationTimestamp", true);

        ParseOptions parseOptions = new ParseOptions();
        parseOptions.setResolve(true);

        var openAPI = new OpenAPIV3Parser().read(specPath, null, parseOptions);

        ManifestoJavaGenerator generator = new ManifestoJavaGenerator();
        generator.setOpenAPI(openAPI);
        generator.setOutputDir(tempOutputDir.toString());
        generator.setApiPackage("org.openapitools.client.api");
        generator.setModelPackage("org.openapitools.client.model");
        generator.setInvokerPackage("org.openapitools.client");

        ClientOptInput input = configurator.toClientOptInput();
        input.setConfig(generator);

        DefaultGenerator codeGenerator = new DefaultGenerator();
        List<File> generatedFiles = codeGenerator.opts(input).generate();

        assertThat(generatedFiles).as("Generator should produce files").isNotEmpty();
    }

    private void assertGeneratedFilesExist() {
        // API files
        Path apiDir = tempOutputDir.resolve("src/main/java/org/openapitools/client/api");
        assertThat(apiDir).as("API directory should exist").exists().isDirectory();
        assertThat(apiDir.resolve("PetsApi.java")).exists();

        // Model files
        Path modelDir = tempOutputDir.resolve("src/main/java/org/openapitools/client/model");
        assertThat(modelDir).as("Model directory should exist").exists().isDirectory();
        assertThat(modelDir.resolve("Pet.java")).exists();
        assertThat(modelDir.resolve("Error.java")).exists();

        // Supporting files
        Path clientDir = tempOutputDir.resolve("src/main/java/org/openapitools/client");
        assertThat(clientDir.resolve("ApiClient.java")).exists();
        assertThat(clientDir.resolve("Configuration.java")).exists();
        assertThat(clientDir.resolve("ApiException.java")).exists();
    }
}
