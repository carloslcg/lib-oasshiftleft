package org.acme.openapi.generator;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.openapitools.codegen.ClientOptInput;
import org.openapitools.codegen.DefaultGenerator;
import org.openapitools.codegen.config.CodegenConfigurator;

/**
 * Integration tests validating that generated SDKs comply with OpenAPI Standards Manifesto.
 *
 * <p>Tests verify that generated code includes:
 *
 * <ul>
 *   <li>Rate limiting support (Manifesto Section 10.1)
 *   <li>ETag support for optimistic locking (Manifesto Section 8.1)
 *   <li>Standard error handling (Manifesto Section 4.1)
 *   <li>Retry-After header handling for 429/503 (Manifesto Section 3.4)
 *   <li>Location header extraction for 201 responses (Manifesto Section 3.2)
 *   <li>Java 25 records for immutable models
 *   <li>HTTP/2 support with pluggable HTTP clients
 * </ul>
 */
@DisplayName("Manifesto Compliance Integration Tests")
class ManifestoComplianceIT {

    private Path outputDir;

    @BeforeEach
    void setUp() throws IOException {
        // Create temporary output directory for generated code
        outputDir = Files.createTempDirectory("manifesto-sdk-test");
    }

    @AfterEach
    void tearDown() throws IOException {
        // Clean up generated code after test
        if (outputDir != null && Files.exists(outputDir)) {
            Files.walk(outputDir)
                    .sorted(Comparator.reverseOrder())
                    .map(Path::toFile)
                    .forEach(File::delete);
        }
    }

    @Test
    @DisplayName("Generated API client should support rate limiting (Manifesto 10.1)")
    void shouldSupportRateLimiting() throws IOException {
        // Given: E-commerce API with rate limiting
        String specPath = getSpecPath("ecommerce-api-complete.yaml");
        Path apiFile = generateAndGetApiFile(specPath, "ProductsApi");

        // When: Read generated API class
        String apiContent = Files.readString(apiFile);

        // Then: Should import RateLimitInfo
        assertThat(apiContent)
                .as("API should import RateLimitInfo for rate limit monitoring")
                .contains("import org.acme.openapi.runtime.RateLimitInfo");

        // Should have getLastRateLimitInfo() method
        assertThat(apiContent)
                .as("API should provide method to access rate limit info")
                .contains("public RateLimitInfo getLastRateLimitInfo()");

        // Should document rate limiting in JavaDoc
        assertThat(apiContent)
                .as("API should document rate limiting in class JavaDoc")
                .contains("This API supports rate limiting (Manifesto Section 10.1)");

        // Should access rate limit interceptor from ApiClient
        assertThat(apiContent)
                .as("API should access rate limit interceptor from ApiClient")
                .contains("apiClient.getRateLimitInterceptor()");
    }

    @Test
    @DisplayName("Generated API client should support ETag for optimistic locking (Manifesto 8.1)")
    void shouldSupportETagOptimisticLocking() throws IOException {
        // Given: E-commerce API with ETag support
        String specPath = getSpecPath("ecommerce-api-complete.yaml");
        Path apiFile = generateAndGetApiFile(specPath, "ProductsApi");

        // When: Read generated API class
        String apiContent = Files.readString(apiFile);

        // Then: Should import ETagResponse
        assertThat(apiContent)
                .as("API should import ETagResponse for conditional requests")
                .contains("import org.acme.openapi.runtime.ETagResponse");

        // Should document ETag support in JavaDoc
        assertThat(apiContent)
                .as("API should document ETag support in class JavaDoc")
                .contains("This API supports ETags for optimistic locking (Manifesto Section 8.1)");

        // Should import Optional for ETag handling
        assertThat(apiContent)
                .as("API should use Optional for ETag values")
                .contains("import java.util.Optional");
    }

    @Test
    @DisplayName("Generated models should use Java 25 records for immutability")
    void shouldUseJavaRecordsForModels() throws IOException {
        // Given: E-commerce API with product model
        String specPath = getSpecPath("ecommerce-api-complete.yaml");

        // When: Generate SDK and read Product model
        generateSDK(specPath, "org.acme.ecommerce");
        Path modelFile = outputDir.resolve("src/main/java/org/acme/ecommerce/model/Product.java");
        assertThat(modelFile).exists();

        String modelContent = Files.readString(modelFile);

        // Then: Should be a record, not a class
        assertThat(modelContent)
                .as("Models should use Java 25 record pattern for immutability")
                .contains("public record Product(");

        // Should not have setters (records are immutable)
        assertThat(modelContent)
                .as("Records should not have setter methods")
                .doesNotContain("public void set");

        // Should not have @Data or @Getter annotations (not using Lombok)
        assertThat(modelContent)
                .as("Should use records instead of Lombok annotations")
                .doesNotContain("@Data")
                .doesNotContain("@Getter");
    }

    @Test
    @DisplayName("Generated API should use ApiClient abstraction, not Jersey")
    void shouldUseApiClientNotJersey() throws IOException {
        // Given: Petstore API
        String specPath = getSpecPath("petstore-api.yaml");
        Path apiFile = generateAndGetApiFile(specPath, "DefaultApi");

        // When: Read generated API class
        String apiContent = Files.readString(apiFile);

        // Then: Should import ApiClient from runtime package
        assertThat(apiContent)
                .as("API should import our ApiClient abstraction")
                .contains("import org.acme.petstore.client.ApiClient");

        // Should NOT use Jersey client
        assertThat(apiContent)
                .as("API should not use Jersey JAX-RS client")
                .doesNotContain("import com.sun.jersey.api.client.GenericType");

        // Should use ApiClient.invokeAPIForResult() for HTTP calls
        assertThat(apiContent)
                .as("API should delegate HTTP calls to ApiClient")
                .contains("apiClient.invokeAPIForResult(");

        // Should use ApiClient for parameter escaping
        assertThat(apiContent)
                .as("API should use ApiClient for parameter escaping")
                .contains("apiClient.escapeString(");
    }

    @Test
    @DisplayName("Generated API should validate required parameters")
    void shouldValidateRequiredParameters() throws IOException {
        // Given: Petstore API with required parameters
        String specPath = getSpecPath("petstore-api.yaml");
        Path apiFile = generateAndGetApiFile(specPath, "DefaultApi");

        // When: Read generated API class
        String apiContent = Files.readString(apiFile);

        // Then: Should validate required parameters using Result.error
        assertThat(apiContent)
                .as("API should validate required parameters using ValidationError")
                .contains("if (")
                .contains("== null)")
                .contains("return error")
                .contains("ValidationError.of");

        // Should have descriptive error message
        assertThat(apiContent)
                .as("Validation error should include parameter name")
                .contains("Missing the required parameter");
    }

    @Test
    @DisplayName("Generated API should NOT have async methods (MVP decision)")
    void shouldNotHaveAsyncMethods() throws IOException {
        // Given: Petstore API
        String specPath = getSpecPath("petstore-api.yaml");
        Path apiFile = generateAndGetApiFile(specPath, "DefaultApi");

        // When: Read generated API class
        String apiContent = Files.readString(apiFile);

        // Then: Should NOT have async methods
        assertThat(apiContent)
                .as("API should not have async methods (skipped for MVP)")
                .doesNotContain("Async(")
                .doesNotContain("CompletableFuture");

        // Should NOT import CompletableFuture
        assertThat(apiContent)
                .as("API should not import async types")
                .doesNotContain("import java.util.concurrent.CompletableFuture");
    }

    @Test
    @DisplayName("Generated API should have default and custom constructors")
    void shouldHaveConstructors() throws IOException {
        // Given: Petstore API
        String specPath = getSpecPath("petstore-api.yaml");
        Path apiFile = generateAndGetApiFile(specPath, "DefaultApi");

        // When: Read generated API class
        String apiContent = Files.readString(apiFile);

        // Then: Should have default constructor
        assertThat(apiContent)
                .as("API should have default constructor with default ApiClient")
                .contains("public DefaultApi()");

        // Should have constructor accepting ApiClient
        assertThat(apiContent)
                .as("API should have constructor accepting custom ApiClient")
                .contains("public DefaultApi(ApiClient apiClient)");

        // Should have getApiClient() accessor
        assertThat(apiContent)
                .as("API should provide access to underlying ApiClient")
                .contains("public ApiClient getApiClient()");
    }

    @Test
    @DisplayName("Generated API operations should have comprehensive JavaDoc")
    void shouldHaveComprehensiveJavaDoc() throws IOException {
        // Given: Petstore API with operation descriptions
        String specPath = getSpecPath("petstore-api.yaml");
        Path apiFile = generateAndGetApiFile(specPath, "DefaultApi");

        // When: Read generated API class
        String apiContent = Files.readString(apiFile);

        // Then: Should have @param tags for parameters
        assertThat(apiContent)
                .as("Operations should document parameters with @param tags")
                .contains("@param ");

        // Should have @return tag for return types
        assertThat(apiContent)
                .as("Operations should document return types")
                .contains("@return Result containing");

        // Should document operation summary and notes
        assertThat(apiContent)
                .as("Operations should include summary from OpenAPI spec")
                .contains("/**");
    }

    @Test
    @DisplayName("Generated API should handle HTTP methods correctly")
    void shouldHandleHttpMethodsCorrectly() throws IOException {
        // Given: E-commerce API with different HTTP methods
        String specPath = getSpecPath("ecommerce-api-complete.yaml");
        Path apiFile = generateAndGetApiFile(specPath, "ProductsApi");

        // When: Read generated API class
        String apiContent = Files.readString(apiFile);

        // Then: Should have GET operations
        assertThat(apiContent).as("API should generate GET operations").contains("\"GET\"");

        // Should have POST operations
        assertThat(apiContent).as("API should generate POST operations").contains("\"POST\"");

        // Should have PUT operations
        assertThat(apiContent).as("API should generate PUT operations").contains("\"PUT\"");

        // Should have DELETE operations
        assertThat(apiContent).as("API should generate DELETE operations").contains("\"DELETE\"");
    }

    @Test
    @DisplayName("Generated API should build proper HTTP requests")
    void shouldBuildProperHttpRequests() throws IOException {
        // Given: Petstore API
        String specPath = getSpecPath("petstore-api.yaml");
        Path apiFile = generateAndGetApiFile(specPath, "DefaultApi");

        // When: Read generated API class
        String apiContent = Files.readString(apiFile);

        // Then: Should build path with parameters
        assertThat(apiContent)
                .as("API should build request path")
                .contains("String localVarPath = ");

        // Should build query parameters list
        assertThat(apiContent)
                .as("API should build query parameters list")
                .contains("List<Pair> localVarQueryParams = new ArrayList<Pair>()");

        // Should build headers map
        assertThat(apiContent)
                .as("API should build request headers map")
                .contains(
                        "Map<String, String> localVarHeaderParams = new HashMap<String, String>()");

        // Should select Accept header
        assertThat(apiContent)
                .as("API should select Accept header for content negotiation")
                .contains("apiClient.selectHeaderAccept(localVarAccepts)");

        // Should handle request body
        assertThat(apiContent)
                .as("API should handle request body serialization")
                .contains("Object localVarPostBody = ");
    }

    @Test
    @DisplayName("Generated API should check response status")
    void shouldCheckResponseStatus() throws IOException {
        // Given: Petstore API
        String specPath = getSpecPath("petstore-api.yaml");
        Path apiFile = generateAndGetApiFile(specPath, "DefaultApi");

        // When: Read generated API class
        String apiContent = Files.readString(apiFile);

        // Then: Should use ResultParser to check response
        assertThat(apiContent)
                .as("API should use ResultParser to validate response status")
                .contains("ResultParser parser = new ResultParser")
                .contains("return parser.parse");

        // Should NOT throw exception on error (uses Result instead)
        assertThat(apiContent)
                .as("API should NOT throw IOException on non-successful response")
                .doesNotContain("throw new IOException");
    }

    // ========== Helper Methods ==========

    /**
     * Gets the absolute path to a test OpenAPI specification.
     *
     * @param fileName the spec file name (e.g., "petstore-api.yaml")
     * @return absolute path to the spec file
     */
    private String getSpecPath(String fileName) {
        String projectRoot = System.getProperty("user.dir");
        String specPath =
                projectRoot + "/../openapi-standards-examples/src/test/resources/" + fileName;

        // Verify spec file exists
        assertThat(Path.of(specPath)).as("OpenAPI spec file should exist: " + fileName).exists();

        return specPath;
    }

    /**
     * Generates an SDK from the given OpenAPI spec and returns the path to a specific API file.
     *
     * @param specPath absolute path to the OpenAPI spec
     * @param apiClassName name of the API class (e.g., "DefaultApi", "ProductsApi")
     * @return path to the generated API file
     */
    private Path generateAndGetApiFile(String specPath, String apiClassName) throws IOException {
        // Determine package name based on spec path
        String packageName;
        String apiPackage;
        String modelPackage;
        String invokerPackage;

        if (specPath.contains("petstore")) {
            packageName = "org.acme.petstore";
            apiPackage = "org.acme.petstore.api";
            modelPackage = "org.acme.petstore.model";
            invokerPackage = "org.acme.petstore.client";
        } else if (specPath.contains("ecommerce")) {
            packageName = "org.acme.ecommerce";
            apiPackage = "org.acme.ecommerce.api";
            modelPackage = "org.acme.ecommerce.model";
            invokerPackage = "org.acme.ecommerce.client";
        } else {
            packageName = "org.acme.generated";
            apiPackage = "org.acme.generated.api";
            modelPackage = "org.acme.generated.model";
            invokerPackage = "org.acme.generated.client";
        }

        generateSDK(specPath, packageName, apiPackage, modelPackage, invokerPackage);

        // Build path to API file
        String apiPath =
                "src/main/java/" + apiPackage.replace('.', '/') + "/" + apiClassName + ".java";
        Path apiFile = outputDir.resolve(apiPath);

        assertThat(apiFile).as("Generated API file should exist").exists();

        return apiFile;
    }

    /**
     * Generates an SDK with simplified package configuration.
     *
     * @param specPath absolute path to the OpenAPI spec
     * @param basePackage base package name for all generated code
     */
    private void generateSDK(String specPath, String basePackage) {
        generateSDK(
                specPath,
                basePackage,
                basePackage + ".api",
                basePackage + ".model",
                basePackage + ".client");
    }

    /**
     * Generates an SDK from the given OpenAPI spec.
     *
     * @param specPath absolute path to the OpenAPI spec
     * @param packageName base package name
     * @param apiPackage API package name
     * @param modelPackage model package name
     * @param invokerPackage invoker/client package name
     */
    private void generateSDK(
            String specPath,
            String packageName,
            String apiPackage,
            String modelPackage,
            String invokerPackage) {
        CodegenConfigurator configurator =
                new CodegenConfigurator()
                        .setGeneratorName("manifesto-java")
                        .setInputSpec(specPath)
                        .setOutputDir(outputDir.toString())
                        .setPackageName(packageName)
                        .setApiPackage(apiPackage)
                        .setModelPackage(modelPackage)
                        .setInvokerPackage(invokerPackage)
                        .addAdditionalProperty("hideGenerationTimestamp", "true")
                        .addAdditionalProperty("supportingFiles", "false");

        ClientOptInput input = configurator.toClientOptInput();
        DefaultGenerator generator = new DefaultGenerator();
        generator.opts(input).generate();
    }
}
