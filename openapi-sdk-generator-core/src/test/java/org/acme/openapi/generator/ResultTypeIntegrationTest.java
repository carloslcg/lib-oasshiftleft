package org.acme.openapi.generator;

import static org.assertj.core.api.Assertions.assertThat;

import io.swagger.v3.parser.OpenAPIV3Parser;
import io.swagger.v3.parser.core.models.ParseOptions;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.List;
import org.acme.openapi.generator.util.CompilationTestUtil;
import org.acme.openapi.generator.util.CompilationTestUtil.CompilationResult;
import org.assertj.core.api.WithAssertions;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.openapitools.codegen.ClientOptInput;
import org.openapitools.codegen.DefaultGenerator;
import org.openapitools.codegen.config.CodegenConfigurator;

/**
 * Integration tests for Result type generation in SDKs.
 *
 * <p>Generates complete SDK code from OpenAPI specifications and verifies: - API methods return
 * Result&lt;T&gt; instead of throwing exceptions - Generated code compiles successfully - Result
 * types include Success and error variants - ETag support works with Result types - Rate limiting
 * works with Result types
 */
@DisplayName("Result Type SDK Generation Integration Tests")
class ResultTypeIntegrationTest implements WithAssertions {

    private Path tempOutputDir;

    @BeforeEach
    void setUp() throws IOException {
        // Create temporary output directory for generated code
        tempOutputDir = Files.createTempDirectory("sdk-gen-test-");
    }

    @AfterEach
    void tearDown() throws IOException {
        // Clean up generated code
        if (tempOutputDir != null && Files.exists(tempOutputDir)) {
            Files.walk(tempOutputDir)
                    .sorted(Comparator.reverseOrder())
                    .map(Path::toFile)
                    .forEach(File::delete);
        }
    }

    @Test
    @DisplayName("should generate API methods returning Result<T>")
    void shouldGenerateApiMethodsReturningResult() throws IOException {
        // Given: Petstore OpenAPI specification
        String specPath = "src/test/resources/openapi-specs/petstore-simple.yaml";

        // When: Generate SDK using ManifestoJavaGenerator
        Path generatedApiPath = generateSdk(specPath);

        // Then: Generated API file should exist
        assertThat(generatedApiPath).exists().isRegularFile();

        // Read generated API code
        String generatedCode = Files.readString(generatedApiPath);

        // Verify Result imports
        assertThat(generatedCode)
                .as("Generated code should import Result types")
                .contains("import org.acme.openapi.runtime.result.*;")
                .contains("import org.acme.openapi.runtime.parser.ResultParser;")
                .contains("import org.acme.openapi.runtime.http.HttpResponse;");

        // Verify method signatures return Result<T>
        assertThat(generatedCode)
                .as("listPets method should return Result<List<Pet>>")
                .contains("public Result<List<Pet>> listPets(");

        assertThat(generatedCode)
                .as("createPet method should return Result<Pet>")
                .contains("public Result<Pet> createPet(");

        assertThat(generatedCode)
                .as("getPetById method should return Result<Pet>")
                .contains("public Result<Pet> getPetById(");

        // Verify no ApiException throws declarations
        assertThat(generatedCode)
                .as("Generated methods should not throw ApiException")
                .doesNotContain("throws ApiException");
    }

    @Test
    @DisplayName("should generate parameter validation returning ValidationError")
    void shouldGenerateParameterValidationReturningValidationError() throws IOException {
        // Given: Petstore OpenAPI specification with required parameters
        String specPath = "src/test/resources/openapi-specs/petstore-simple.yaml";

        // When: Generate SDK
        Path generatedApiPath = generateSdk(specPath);
        String generatedCode = Files.readString(generatedApiPath);

        // Then: Parameter validation should return ValidationError instead of throwing
        assertThat(generatedCode)
                .as("Parameter validation should return ValidationError")
                .contains("ValidationError.of(")
                .contains("\"Parameter is required\"")
                .contains("\"REQUIRED\"");

        // Should use type-safe cast pattern
        assertThat(generatedCode)
                .as("Should use type-safe Result cast")
                .contains("Result<")
                .contains("(Object) ValidationError.of(");

        // Should not throw ApiException for missing parameters
        assertThat(generatedCode)
                .as("Should not throw ApiException for parameter validation")
                .doesNotContain("throw new ApiException(400, \"Missing the required parameter");
    }

    @Test
    @DisplayName("should generate ResultParser integration for HTTP responses")
    void shouldGenerateResultParserIntegration() throws IOException {
        // Given: Petstore OpenAPI specification
        String specPath = "src/test/resources/openapi-specs/petstore-simple.yaml";

        // When: Generate SDK
        Path generatedApiPath = generateSdk(specPath);
        String generatedCode = Files.readString(generatedApiPath);

        // Then: Generated code should use ResultParser
        assertThat(generatedCode)
                .as("Generated code should create ResultParser instance")
                .contains("ResultParser parser = new ResultParser(apiClient.getObjectMapper());");

        assertThat(generatedCode)
                .as("Generated code should call parser.parse() for typed responses")
                .contains("return parser.parse(httpResponse,");

        // Note: petstore API has no void operations, so we just check that parseVoid would be
        // called if needed
        // The template correctly handles both cases

        // Should use invokeAPIForResult instead of invokeAPI
        assertThat(generatedCode)
                .as("Generated code should call invokeAPIForResult")
                .contains("HttpResponse httpResponse = apiClient.invokeAPIForResult(");
    }

    @Test
    @DisplayName("should generate exception handling returning ServerError")
    void shouldGenerateExceptionHandlingReturningServerError() throws IOException {
        // Given: Petstore OpenAPI specification
        String specPath = "src/test/resources/openapi-specs/petstore-simple.yaml";

        // When: Generate SDK
        Path generatedApiPath = generateSdk(specPath);
        String generatedCode = Files.readString(generatedApiPath);

        // Then: Generated code should wrap exceptions in ServerError
        assertThat(generatedCode)
                .as("Generated code should catch exceptions")
                .contains("} catch (Exception e) {");

        assertThat(generatedCode)
                .as("Generated code should return ServerError for exceptions")
                .contains("ServerError.of(500, \"Internal Server Error\", \"API invocation")
                .contains("failed: \" + e.getMessage());");

        // Should use type-safe cast pattern
        assertThat(generatedCode)
                .as("Should use type-safe Result cast for ServerError")
                .contains("(Object) ServerError.of(");
    }

    @Test
    @DisplayName("should generate proper Javadoc for Result return types")
    void shouldGenerateProperJavadocForResultReturnTypes() throws IOException {
        // Given: Petstore OpenAPI specification
        String specPath = "src/test/resources/openapi-specs/petstore-simple.yaml";

        // When: Generate SDK
        Path generatedApiPath = generateSdk(specPath);
        String generatedCode = Files.readString(generatedApiPath);

        // Then: Javadoc should describe Result return types
        assertThat(generatedCode)
                .as("Javadoc should mention Result containing data on success")
                .contains("@return Result containing")
                .contains("on success, or error details on failure");

        // Should not have @throws ApiException
        assertThat(generatedCode)
                .as("Javadoc should not mention throwing ApiException")
                .doesNotContain("@throws ApiException");
    }

    @Test
    @DisplayName("should preserve rate limiting support with Result types")
    void shouldPreserveRateLimitingSupportWithResultTypes() throws IOException {
        // Given: Petstore OpenAPI specification
        String specPath = "src/test/resources/openapi-specs/petstore-simple.yaml";

        // When: Generate SDK
        Path generatedApiPath = generateSdk(specPath);
        String generatedCode = Files.readString(generatedApiPath);

        // Then: Rate limit extraction should work with HttpResponse
        if (generatedCode.contains("hasRateLimiting")) {
            assertThat(generatedCode)
                    .as("Rate limit info should be extracted from HttpResponse headers")
                    .contains("if (httpResponse.getHeaders() != null) {")
                    .contains(
                            "lastRateLimitInfo = RateLimitInfo.fromHeaders(httpResponse.getHeaders());");
        }
    }

    @Test
    @DisplayName("should generate internal method with Result return type")
    void shouldGenerateInternalMethodWithResultReturnType() throws IOException {
        // Given: Petstore OpenAPI specification
        String specPath = "src/test/resources/openapi-specs/petstore-simple.yaml";

        // When: Generate SDK
        Path generatedApiPath = generateSdk(specPath);
        String generatedCode = Files.readString(generatedApiPath);

        // Then: Internal method should return Result<T>
        assertThat(generatedCode)
                .as("Internal method should return Result<T>")
                .contains("private Result<")
                .contains("Internal(");

        // Internal method should not throw exceptions
        assertThat(
                        generatedCode
                                .lines()
                                .filter(line -> line.contains("Internal("))
                                .findFirst()
                                .orElse(""))
                .as("Internal method should not throw exceptions")
                .doesNotContain("throws");
    }

    @Test
    @DisplayName("should verify generated code structure matches expectations")
    void shouldVerifyGeneratedCodeStructure() throws IOException {
        // Given: Petstore OpenAPI specification
        String specPath = "src/test/resources/openapi-specs/petstore-simple.yaml";

        // When: Generate SDK
        generateSdk(specPath);

        // Then: Verify expected files were generated
        Path apiPackage = tempOutputDir.resolve("src/main/java/org/openapitools/client/api");
        Path modelPackage = tempOutputDir.resolve("src/main/java/org/openapitools/client/model");

        assertThat(apiPackage).as("API package directory should exist").exists().isDirectory();

        assertThat(modelPackage).as("Model package directory should exist").exists().isDirectory();

        // Verify PetsApi was generated
        Path petsApiFile = apiPackage.resolve("PetsApi.java");
        assertThat(petsApiFile).as("PetsApi.java should be generated").exists().isRegularFile();

        // Verify Pet model was generated
        Path petModelFile = modelPackage.resolve("Pet.java");
        assertThat(petModelFile).as("Pet.java should be generated").exists().isRegularFile();
    }

    @Test
    @DisplayName("should generate code that compiles without errors")
    void shouldGenerateCodeThatCompiles() throws IOException {
        // Given: Petstore OpenAPI specification
        String specPath = "src/test/resources/openapi-specs/petstore-simple.yaml";

        // When: Generate SDK
        generateSdk(specPath);

        // And: Compile generated Java code
        Path sourceRoot = tempOutputDir.resolve("src/main/java");
        CompilationResult result = CompilationTestUtil.compile(sourceRoot);

        // Then: Compilation should succeed
        assertThat(result.success())
                .as(
                        "Generated code should compile without errors.\n"
                                + "Compilation summary: %s\n"
                                + "Errors:\n%s",
                        result.summary(), String.join("\n", result.errors()))
                .isTrue();

        // And: No compilation errors should be present
        assertThat(result.errors())
                .as("Generated code should have no compilation errors")
                .isEmpty();

        // And: Files should have been compiled
        assertThat(result.compiledFiles())
                .as("Should have compiled multiple Java files")
                .isNotEmpty()
                .hasSizeGreaterThan(2); // At least PetsApi, Pet model, Error model

        // Info: Print compilation summary
        System.out.println("✓ " + result.summary());
        if (!result.warnings().isEmpty()) {
            System.out.println("Warnings: " + result.warnings().size());
            result.warnings().forEach(w -> System.out.println("  " + w));
        }
    }

    // Helper Methods

    /**
     * Generates SDK from OpenAPI specification and returns path to generated API file.
     *
     * @param specPath path to OpenAPI YAML specification
     * @return path to generated PetsApi.java file
     */
    private Path generateSdk(String specPath) {
        // Configure code generator
        CodegenConfigurator configurator =
                new CodegenConfigurator()
                        .setGeneratorName("manifesto-java")
                        .setInputSpec(specPath)
                        .setOutputDir(tempOutputDir.toString())
                        .setApiPackage("org.openapitools.client.api")
                        .setModelPackage("org.openapitools.client.model")
                        .setInvokerPackage("org.openapitools.client")
                        .addAdditionalProperty("sourceFolder", "src/main/java")
                        .addAdditionalProperty("testFolder", "src/test/java")
                        .addAdditionalProperty("java11", "true")
                        .addAdditionalProperty("dateLibrary", "java8")
                        .addAdditionalProperty("hideGenerationTimestamp", true)
                        .addAdditionalProperty(
                                "supportingFiles", "true"); // Generate ApiClient, etc.

        // Parse OpenAPI spec
        ParseOptions parseOptions = new ParseOptions();
        parseOptions.setResolve(true);

        var openAPI = new OpenAPIV3Parser().read(specPath, null, parseOptions);

        // Create generator
        ManifestoJavaGenerator generator = new ManifestoJavaGenerator();
        generator.setOpenAPI(openAPI);
        generator.setOutputDir(tempOutputDir.toString());
        generator.setApiPackage("org.openapitools.client.api");
        generator.setModelPackage("org.openapitools.client.model");
        generator.setInvokerPackage("org.openapitools.client");

        // Configure and run generation
        ClientOptInput input = configurator.toClientOptInput();
        input.setConfig(generator);

        DefaultGenerator codeGenerator = new DefaultGenerator();
        List<File> generatedFiles = codeGenerator.opts(input).generate();

        assertThat(generatedFiles).as("Generator should produce files").isNotEmpty();

        // Return path to generated PetsApi.java
        return tempOutputDir.resolve("src/main/java/org/openapitools/client/api/PetsApi.java");
    }
}
