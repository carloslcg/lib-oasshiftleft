package org.acme.openapi.generator;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.openapitools.codegen.ClientOptInput;
import org.openapitools.codegen.DefaultGenerator;
import org.openapitools.codegen.config.CodegenConfigurator;

/**
 * Integration test for SDK generation from Petstore OpenAPI spec.
 *
 * <p>Validates that the ManifestoJavaGenerator can successfully generate a working SDK from a real
 * OpenAPI specification.
 */
class PetstoreSdkGenerationIT {

    private Path outputDir;

    @BeforeEach
    void setUp() throws IOException {
        // Create temporary output directory for generated code
        outputDir = Files.createTempDirectory("petstore-sdk-test");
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
    void shouldGeneratePetstoreSDK() {
        // Given: Petstore OpenAPI specification
        // Use absolute path to the spec file in the examples module
        String projectRoot = System.getProperty("user.dir");
        String specPath =
                projectRoot + "/../openapi-standards-examples/src/test/resources/petstore-api.yaml";

        // Verify spec file exists
        assertThat(Path.of(specPath)).exists();

        // Configure the generator
        CodegenConfigurator configurator =
                new CodegenConfigurator()
                        .setGeneratorName("manifesto-java")
                        .setInputSpec(specPath)
                        .setOutputDir(outputDir.toString())
                        .setPackageName("org.acme.petstore")
                        .setApiPackage("org.acme.petstore.api")
                        .setModelPackage("org.acme.petstore.model")
                        .setInvokerPackage("org.acme.petstore.client")
                        .addAdditionalProperty("hideGenerationTimestamp", "true")
                        .addAdditionalProperty("supportingFiles", "false");

        // When: Generate SDK
        ClientOptInput input = configurator.toClientOptInput();
        DefaultGenerator generator = new DefaultGenerator();
        generator.opts(input).generate();

        // Then: Verify generated files exist
        Path apiDir = outputDir.resolve("src/main/java/org/acme/petstore/api");
        assertThat(apiDir).exists().isDirectory();

        // Verify API class was generated
        Path petsApiFile = apiDir.resolve("DefaultApi.java");
        assertThat(petsApiFile).exists().isRegularFile();

        // Print generated file for inspection
        System.out.println("\n========== Generated API File ==========");
        System.out.println("File: " + petsApiFile);

        // Verify generated API class content
        try {
            String apiContent = Files.readString(petsApiFile);
            System.out.println(apiContent);
            System.out.println("\n========================================\n");

            // Should use ApiClient instead of Jersey
            assertThat(apiContent).contains("import org.acme.petstore.client.ApiClient");
            assertThat(apiContent).doesNotContain("javax.ws.rs");
            assertThat(apiContent).doesNotContain("GenericType");

            // Should have constructor accepting ApiClient
            assertThat(apiContent).contains("public DefaultApi(ApiClient apiClient)");

            // Should have listPets operation
            assertThat(apiContent).contains("public Result<PetList> listPets()");

            // Should have createPet operation
            assertThat(apiContent).contains("public Result<Pet> createPet(Pet pet)");

            // Should have getPetById operation
            assertThat(apiContent).contains("public Result<Pet> getPetById(Long petId)");

            // Should NOT have async variants (skipped for MVP)
            assertThat(apiContent).doesNotContain("Async(");
            assertThat(apiContent).doesNotContain("CompletableFuture");

            // Should use ApiClient.invokeAPIForResult() for HTTP calls
            assertThat(apiContent).contains("apiClient.invokeAPIForResult(");

            // Should use ResultParser for response parsing
            assertThat(apiContent).contains("ResultParser parser = new ResultParser");

        } catch (IOException e) {
            throw new AssertionError("Failed to read generated API file", e);
        }

        // Verify model classes were generated
        Path modelDir = outputDir.resolve("src/main/java/org/acme/petstore/model");
        assertThat(modelDir).exists().isDirectory();

        Path petFile = modelDir.resolve("Pet.java");
        assertThat(petFile).exists().isRegularFile();

        // Print Pet model for inspection
        System.out.println("\n========== Generated Pet Model ==========");
        System.out.println("File: " + petFile);
        try {
            String petContent = Files.readString(petFile);
            System.out.println(petContent);
            System.out.println("\n========================================\n");

            // Verify it's using Java records
            assertThat(petContent).contains("public record Pet(");
        } catch (IOException e) {
            throw new AssertionError("Failed to read generated Pet model", e);
        }

        Path petListFile = modelDir.resolve("PetList.java");
        assertThat(petListFile).exists().isRegularFile();
    }
}
