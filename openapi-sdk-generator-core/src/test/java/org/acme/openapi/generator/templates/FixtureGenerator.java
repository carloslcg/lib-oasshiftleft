package org.acme.openapi.generator.templates;

import com.diffplug.spotless.Formatter;
import com.diffplug.spotless.LineEnding;
import com.diffplug.spotless.java.GoogleJavaFormatStep;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.List;
import java.util.stream.Stream;
import org.openapitools.codegen.ClientOptInput;
import org.openapitools.codegen.DefaultGenerator;
import org.openapitools.codegen.config.CodegenConfigurator;

/**
 * Utility class for generating fixture files from OpenAPI specifications.
 *
 * <p>This class generates code from OpenAPI specs and copies the formatted output to the fixtures
 * directory. Fixtures serve as the expected output for template tests.
 *
 * <p>Usage:
 *
 * <pre>{@code
 * // Generate fixtures for a specific spec
 * FixtureGenerator.generateFixtures("petstore-simple");
 *
 * // Generate fixtures for all specs
 * FixtureGenerator.generateAllFixtures();
 * }</pre>
 *
 * <p>Generated fixtures are placed in: {@code
 * src/test/resources/fixtures/{spec-name}/manifesto-java/}
 */
public class FixtureGenerator {

    private static final String SPEC_DIR =
            "openapi-sdk-generator-core/src/test/resources/openapi-specs";
    private static final String FIXTURE_DIR =
            "openapi-sdk-generator-core/src/test/resources/fixtures";
    private static final String TEMP_DIR = "openapi-sdk-generator-core/target/fixture-generation";

    /**
     * Generate fixtures for all OpenAPI specs in the openapi-specs directory.
     *
     * @throws IOException if file operations fail
     */
    public static void generateAllFixtures() throws IOException {
        Path specPath = Paths.get(SPEC_DIR);
        if (!Files.exists(specPath)) {
            throw new IOException("Spec directory does not exist: " + SPEC_DIR);
        }

        try (Stream<Path> files = Files.list(specPath)) {
            files.filter(path -> path.toString().endsWith(".yaml"))
                    .forEach(
                            path -> {
                                String fileName = path.getFileName().toString();
                                String specName = fileName.replace(".yaml", "");
                                try {
                                    generateFixtures(specName);
                                } catch (IOException e) {
                                    System.err.println(
                                            "Failed to generate fixtures for "
                                                    + specName
                                                    + ": "
                                                    + e.getMessage());
                                }
                            });
        }
    }

    /**
     * Generate fixtures for a specific OpenAPI specification.
     *
     * @param specName the spec file name without .yaml extension (e.g., "petstore-simple")
     * @throws IOException if file operations fail
     */
    public static void generateFixtures(String specName) throws IOException {
        System.out.println("Generating fixtures for: " + specName);

        // 1. Configure code generation
        Path specPath = Paths.get(SPEC_DIR, specName + ".yaml");
        if (!Files.exists(specPath)) {
            throw new IOException("Spec file does not exist: " + specPath);
        }

        Path tempOutput = Paths.get(TEMP_DIR, specName);
        Files.createDirectories(tempOutput);

        CodegenConfigurator configurator =
                new CodegenConfigurator()
                        .setGeneratorName("manifesto-java")
                        .setInputSpec(specPath.toAbsolutePath().toString())
                        .setOutputDir(tempOutput.toAbsolutePath().toString())
                        .addAdditionalProperty("hideGenerationTimestamp", true)
                        .addAdditionalProperty("skipOperationExample", true);

        // 2. Generate code
        ClientOptInput input = configurator.toClientOptInput();
        DefaultGenerator generator = new DefaultGenerator();
        generator.opts(input).generate();

        // 3. Format and copy generated files to fixtures
        Path fixtureBase = Paths.get(FIXTURE_DIR, specName, "manifesto-java");

        // Copy main source files
        Path generatedSrc = tempOutput.resolve("src/main/java");
        if (Files.exists(generatedSrc)) {
            copyAndFormatFiles(generatedSrc, fixtureBase);
        }

        // Copy documentation files
        Path generatedDocs = tempOutput.resolve("docs");
        if (Files.exists(generatedDocs)) {
            copyAndFormatFiles(generatedDocs, fixtureBase.resolve("docs"));
        }

        // Copy test files
        Path generatedTests = tempOutput.resolve("src/test/java");
        if (Files.exists(generatedTests)) {
            copyAndFormatFiles(generatedTests, fixtureBase.resolve("test"));
        }

        System.out.println("✅ Fixtures generated successfully: " + fixtureBase);
    }

    /**
     * Recursively copy and format Java files from source to destination.
     *
     * @param source the source directory
     * @param destination the destination directory
     * @throws IOException if file operations fail
     */
    private static void copyAndFormatFiles(Path source, Path destination) throws IOException {
        try (Stream<Path> files = Files.walk(source)) {
            files.forEach(
                    sourcePath -> {
                        try {
                            Path relativePath = source.relativize(sourcePath);
                            Path targetPath = destination.resolve(relativePath);

                            if (Files.isDirectory(sourcePath)) {
                                Files.createDirectories(targetPath);
                            } else if (sourcePath.toString().endsWith(".java")) {
                                // Format Java files before copying
                                String content = Files.readString(sourcePath);
                                String formatted = formatCode(content);
                                Files.createDirectories(targetPath.getParent());
                                Files.writeString(targetPath, formatted);
                                System.out.println("  📄 " + relativePath);
                            } else if (sourcePath.toString().endsWith(".md")) {
                                // Copy Markdown documentation files
                                Files.createDirectories(targetPath.getParent());
                                Files.copy(
                                        sourcePath,
                                        targetPath,
                                        StandardCopyOption.REPLACE_EXISTING);
                                System.out.println("  📝 " + relativePath);
                            } else {
                                // Skip other files (.openapi-generator-ignore, etc.)
                            }
                        } catch (IOException e) {
                            System.err.println(
                                    "Failed to copy " + sourcePath + ": " + e.getMessage());
                        }
                    });
        }
    }

    /**
     * Format Java code using Spotless with Google Java Format (AOSP style).
     *
     * @param code the Java code to format
     * @return formatted code, or original code if formatting fails
     */
    private static String formatCode(String code) {
        try (Formatter formatter =
                Formatter.builder()
                        .lineEndingsPolicy(LineEnding.UNIX.createPolicy())
                        .steps(List.of(GoogleJavaFormatStep.create("1.22.0", "AOSP", null)))
                        .build()) {

            return formatter.compute(code, new File("temp.java"));
        } catch (Exception e) {
            System.err.println(
                    "Warning: Code formatting failed, using unformatted code: " + e.getMessage());
            return code;
        }
    }

    /**
     * Main method for command-line execution.
     *
     * <p>Usage:
     *
     * <pre>
     * # Generate fixtures for all specs
     * mvn exec:java -Dexec.mainClass="org.acme.openapi.generator.templates.FixtureGenerator"
     *
     * # Generate fixtures for specific spec
     * mvn exec:java -Dexec.mainClass="org.acme.openapi.generator.templates.FixtureGenerator" \
     *   -Dexec.args="petstore-simple"
     * </pre>
     *
     * @param args optional spec name(s) to generate fixtures for
     */
    public static void main(String[] args) {
        try {
            if (args.length == 0) {
                System.out.println("Generating fixtures for all OpenAPI specs...\n");
                generateAllFixtures();
            } else {
                for (String specName : args) {
                    generateFixtures(specName);
                    System.out.println();
                }
            }
            System.out.println("\n✅ Fixture generation complete!");
        } catch (IOException e) {
            System.err.println("❌ Fixture generation failed: " + e.getMessage());
            e.printStackTrace();
            System.exit(1);
        }
    }
}
