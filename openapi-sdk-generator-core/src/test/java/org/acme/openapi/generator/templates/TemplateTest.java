package org.acme.openapi.generator.templates;

import static org.assertj.core.api.Assertions.assertThat;

import com.diffplug.spotless.Formatter;
import com.diffplug.spotless.LineEnding;
import com.diffplug.spotless.java.GoogleJavaFormatStep;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.assertj.core.api.WithAssertions;
import org.openapitools.codegen.ClientOptInput;
import org.openapitools.codegen.DefaultGenerator;
import org.openapitools.codegen.config.CodegenConfigurator;

/**
 * Template testing interface providing fixture-based validation for Mustache templates.
 *
 * <p>This interface follows the pattern from MicroGen repository for testing code generation
 * templates. It provides default methods for:
 *
 * <ul>
 *   <li>Generating code from OpenAPI specifications
 *   <li>Loading fixture files (expected output)
 *   <li>Formatting code with Spotless (matching project configuration)
 *   <li>Comparing generated code against fixtures
 * </ul>
 *
 * <p>Concrete test classes should implement this interface and provide:
 *
 * <ul>
 *   <li>{@link #templateToTest()} - Which template to validate
 *   <li>Parameterized test methods with spec + fixture combinations
 * </ul>
 *
 * <p>Example usage:
 *
 * <pre>{@code
 * class ApiClientTemplateIT implements TemplateTest {
 *     @Override
 *     public TemplateType templateToTest() {
 *         return TemplateType.API_CLIENT;
 *     }
 *
 *     @ParameterizedTest
 *     @CsvSource({
 *         "petstore-simple, DefaultApi.java",
 *         "minimal-api, DefaultApi.java"
 *     })
 *     void shouldGenerateCorrectApiClass(
 *         String specFile,
 *         String expectedFile,
 *         @TempDir Path tempDirectory
 *     ) throws IOException {
 *         executeTest(specFile, expectedFile, tempDirectory);
 *     }
 * }
 * }</pre>
 */
public interface TemplateTest extends WithAssertions {

    /**
     * Specify which template type this test validates.
     *
     * @return the template type being tested
     */
    TemplateType templateToTest();

    /**
     * Whether to format generated and fixture code before comparison. Default is true to normalize
     * formatting differences for Java files, false for non-Java files.
     *
     * @return true if code should be formatted (default for Java), false otherwise
     */
    default boolean shouldFormat() {
        TemplateType template = templateToTest();
        // Only format Java code, not markdown documentation
        return template != TemplateType.API_DOC && template != TemplateType.MODEL_DOC;
    }

    /**
     * Execute a template test by generating code and comparing against a fixture.
     *
     * <p>Test workflow:
     *
     * <ol>
     *   <li>Load OpenAPI spec from {@code openapi-specs/{specFile}.yaml}
     *   <li>Generate code using ManifestoJavaGenerator
     *   <li>Load expected output from {@code fixtures/{specFile}/manifesto-java/...}
     *   <li>Format both generated and fixture code with Spotless (if {@link #shouldFormat()})
     *   <li>Assert equality using AssertJ
     * </ol>
     *
     * @param specFile the OpenAPI spec file name (without .yaml extension)
     * @param expectedFile the expected output file name (e.g., "DefaultApi.java")
     * @param tempDirectory temporary directory for code generation (JUnit @TempDir)
     * @throws IOException if file operations fail
     */
    default void executeTest(String specFile, String expectedFile, Path tempDirectory)
            throws IOException {
        // 1. Configure code generation
        TemplateType template = templateToTest();
        String specPath =
                getClass()
                        .getClassLoader()
                        .getResource("openapi-specs/" + specFile + ".yaml")
                        .getPath();

        CodegenConfigurator configurator =
                new CodegenConfigurator()
                        .setGeneratorName("manifesto-java")
                        .setInputSpec(specPath)
                        .setOutputDir(tempDirectory.toString())
                        .addAdditionalProperty("hideGenerationTimestamp", true)
                        .addAdditionalProperty("skipOperationExample", true);

        // 2. Generate code
        ClientOptInput input = configurator.toClientOptInput();
        DefaultGenerator generator = new DefaultGenerator();
        generator.opts(input).generate();

        // 3. Load generated file
        String generatedPath = getGeneratedFilePath(template, expectedFile);
        Path generatedFilePath = tempDirectory.resolve(generatedPath);
        assertThat(generatedFilePath).exists();
        String generatedCode = Files.readString(generatedFilePath);

        // 4. Load fixture file
        String fixturePath = getFixtureFilePath(specFile, template, expectedFile);
        String fixtureCode =
                new String(
                        getClass()
                                .getClassLoader()
                                .getResourceAsStream(fixturePath)
                                .readAllBytes());

        // 5. Normalize and format both for comparison
        String normalizedGenerated = normalizeCode(generatedCode);
        String normalizedFixture = normalizeCode(fixtureCode);

        String formattedGenerated =
                shouldFormat() ? formatCode(normalizedGenerated) : normalizedGenerated;
        String formattedFixture =
                shouldFormat() ? formatCode(normalizedFixture) : normalizedFixture;

        // 6. Assert equality
        assertThat(formattedGenerated)
                .as("Generated code for %s should match fixture %s", specFile, expectedFile)
                .isEqualTo(formattedFixture);
    }

    /**
     * Normalize code by removing timestamps and other variable content.
     *
     * <p>This removes content that changes between code generations to allow meaningful comparison:
     *
     * <ul>
     *   <li>Timestamps in @Generated annotations
     * </ul>
     *
     * @param code the code to normalize
     * @return normalized code with variable content removed
     */
    default String normalizeCode(String code) {
        // Remove timestamp from @Generated annotation
        // Pattern: date = "2025-11-24T15:52:15.224281-08:00[America/Los_Angeles]"
        return code.replaceAll(
                "date = \"\\d{4}-\\d{2}-\\d{2}T\\d{2}:\\d{2}:\\d{2}\\.\\d+[^\"]*\"",
                "date = \"<timestamp>\"");
    }

    /**
     * Format Java code using Spotless with Google Java Format (AOSP style).
     *
     * <p>This matches the configuration in the parent pom.xml:
     *
     * <pre>{@code
     * <plugin>
     *     <groupId>com.diffplug.spotless</groupId>
     *     <artifactId>spotless-maven-plugin</artifactId>
     *     <configuration>
     *         <java>
     *             <googleJavaFormat>
     *                 <style>AOSP</style>
     *             </googleJavaFormat>
     *         </java>
     *     </configuration>
     * </plugin>
     * }</pre>
     *
     * @param code the Java code to format
     * @return formatted code, or original code if formatting fails
     */
    default String formatCode(String code) {
        // Create Spotless formatter with Google Java Format (AOSP style)
        // This matches the configuration in the parent pom.xml
        try (Formatter formatter =
                Formatter.builder()
                        .lineEndingsPolicy(LineEnding.UNIX.createPolicy())
                        .steps(List.of(GoogleJavaFormatStep.create("1.22.0", "AOSP", null)))
                        .build()) {
            return formatter.compute(code, new File("temp.java"));
        } catch (Exception e) {
            // If formatting fails, return original code
            // This allows tests to proceed even if formatter has issues
            System.err.println(
                    "Warning: Code formatting failed, comparing unformatted code: "
                            + e.getMessage());
            return code;
        }
    }

    /**
     * Get the generated file path based on template type and expected file name.
     *
     * @param template the template type
     * @param expectedFile the expected file name
     * @return the generated file path
     */
    default String getGeneratedFilePath(TemplateType template, String expectedFile) {
        return switch (template) {
            case API_CLIENT, POJO, MODEL, ERROR_RECORD ->
                    "src/main/java/invalidPackageName/" + expectedFile;
            case API_TEST -> "src/test/java/invalidPackageName/" + expectedFile;
            case API_DOC, MODEL_DOC -> "docs/" + expectedFile;
        };
    }

    /**
     * Get the fixture file path based on spec name, template type, and expected file name.
     *
     * @param specFile the spec file name
     * @param template the template type
     * @param expectedFile the expected file name
     * @return the fixture file path
     */
    default String getFixtureFilePath(String specFile, TemplateType template, String expectedFile) {
        String basePath = "fixtures/" + specFile + "/manifesto-java/";
        return switch (template) {
            case API_CLIENT, POJO, MODEL, ERROR_RECORD ->
                    basePath + "invalidPackageName/" + expectedFile;
            case API_TEST -> basePath + "test/invalidPackageName/" + expectedFile;
            case API_DOC, MODEL_DOC -> basePath + "docs/" + expectedFile;
        };
    }

    /**
     * Helper method to load an OpenAPI spec file from test resources.
     *
     * @param specFileName the spec file name (e.g., "petstore-simple")
     * @return the full path to the spec file
     */
    default String getSpecPath(String specFileName) {
        return getClass()
                .getClassLoader()
                .getResource("openapi-specs/" + specFileName + ".yaml")
                .getPath();
    }

    /**
     * Helper method to get the fixture directory path for a given spec.
     *
     * @param specFileName the spec file name (e.g., "petstore-simple")
     * @return the fixture directory path
     */
    default String getFixturePath(String specFileName) {
        return "fixtures/" + specFileName + "/manifesto-java/";
    }
}
