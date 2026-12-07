package org.acme.openapi.generator.fixtures;

import com.diffplug.spotless.Formatter;
import com.diffplug.spotless.LineEnding;
import com.diffplug.spotless.java.GoogleJavaFormatStep;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;
import org.openapitools.codegen.ClientOptInput;
import org.openapitools.codegen.DefaultGenerator;
import org.openapitools.codegen.config.CodegenConfigurator;

/**
 * Utility to regenerate test fixtures from templates.
 *
 * <p>This ensures fixtures match the exact output of the current template, preventing manual
 * editing errors.
 *
 * <p>Usage:
 *
 * <pre>{@code
 * ./mvnw exec:java -pl openapi-sdk-generator-core \
 *   -Dexec.mainClass="org.acme.openapi.generator.fixtures.FixtureGenerator" \
 *   -Dexec.args="petstore-simple PetsApi.java"
 * }</pre>
 */
public class FixtureGenerator {

    public static void main(String[] args) throws IOException {
        if (args.length < 2) {
            System.err.println("Usage: FixtureGenerator <specName> <apiFileName>");
            System.err.println("Example: FixtureGenerator petstore-simple PetsApi.java");
            System.exit(1);
        }

        String specName = args[0];
        String apiFileName = args[1];

        System.out.println("=".repeat(80));
        System.out.println("Fixture Generator for Manifesto Java SDK");
        System.out.println("=".repeat(80));
        System.out.println();
        System.out.println("Spec: " + specName);
        System.out.println("API File: " + apiFileName);
        System.out.println();

        // 1. Resolve paths
        Path specPath =
                Paths.get("src/test/resources/openapi-specs/" + specName + ".yaml")
                        .toAbsolutePath();
        Path fixturePath =
                Paths.get(
                                "src/test/resources/fixtures/"
                                        + specName
                                        + "/manifesto-java/invalidPackageName/"
                                        + apiFileName)
                        .toAbsolutePath();
        Path tempDir = Files.createTempDirectory("fixture-gen-");

        System.out.println("Spec path: " + specPath);
        System.out.println("Fixture path: " + fixturePath);
        System.out.println("Temp dir: " + tempDir);
        System.out.println();

        if (!Files.exists(specPath)) {
            System.err.println("ERROR: Spec file not found: " + specPath);
            System.exit(1);
        }

        // 2. Generate code
        System.out.println("Step 1: Generating code from template...");
        CodegenConfigurator configurator =
                new CodegenConfigurator()
                        .setGeneratorName("manifesto-java")
                        .setInputSpec(specPath.toString())
                        .setOutputDir(tempDir.toString())
                        .addAdditionalProperty("hideGenerationTimestamp", true)
                        .addAdditionalProperty("skipOperationExample", true);

        ClientOptInput input = configurator.toClientOptInput();
        DefaultGenerator generator = new DefaultGenerator();
        List<File> generatedFiles = generator.opts(input).generate();

        System.out.println("✓ Generated " + generatedFiles.size() + " files in " + tempDir);
        System.out.println();

        // 3. Locate generated API file
        Path generatedApiPath = tempDir.resolve("src/main/java/invalidPackageName/" + apiFileName);

        if (!Files.exists(generatedApiPath)) {
            System.err.println("ERROR: Generated API file not found: " + generatedApiPath);
            System.err.println("Generated files:");
            generatedFiles.forEach(
                    f -> System.err.println("  - " + tempDir.relativize(f.toPath())));
            System.exit(1);
        }

        System.out.println("Step 2: Loading generated code...");
        String generatedCode = Files.readString(generatedApiPath);
        System.out.println("✓ Loaded " + generatedCode.lines().count() + " lines");
        System.out.println();

        // 4. Normalize timestamps
        System.out.println("Step 3: Normalizing timestamps...");
        String normalizedCode =
                generatedCode.replaceAll(
                        "date = \"\\d{4}-\\d{2}-\\d{2}T\\d{2}:\\d{2}:\\d{2}\\.\\d+[^\"]*\"",
                        "date = \"<timestamp>\"");
        System.out.println("✓ Timestamps normalized");
        System.out.println();

        // 5. Format with Spotless
        System.out.println("Step 4: Formatting with Spotless (Google Java Format, AOSP)...");
        String formattedCode = formatCode(normalizedCode);
        System.out.println("✓ Code formatted");
        System.out.println();

        // 6. Ensure fixture directory exists
        Files.createDirectories(fixturePath.getParent());

        // 7. Write fixture
        System.out.println("Step 5: Writing fixture to " + fixturePath + "...");
        Files.writeString(fixturePath, formattedCode);
        System.out.println("✓ Fixture written");
        System.out.println();

        // 8. Cleanup
        System.out.println("Step 6: Cleaning up temporary files...");
        deleteRecursively(tempDir);
        System.out.println("✓ Cleanup complete");
        System.out.println();

        // 9. Success
        System.out.println("=".repeat(80));
        System.out.println("SUCCESS: Fixture regenerated!");
        System.out.println("=".repeat(80));
        System.out.println();
        System.out.println("Fixture location: " + fixturePath);
        System.out.println("Lines: " + formattedCode.lines().count());
        System.out.println();
        System.out.println("Next steps:");
        System.out.println("1. Review the generated fixture");
        System.out.println("2. Remove @Disabled from ApiClientTemplateTest");
        System.out.println("3. Run: ./mvnw test -Dtest=ApiClientTemplateTest");
    }

    private static String formatCode(String code) {
        try (Formatter formatter =
                Formatter.builder()
                        .lineEndingsPolicy(LineEnding.UNIX.createPolicy())
                        .steps(List.of(GoogleJavaFormatStep.create("1.22.0", "AOSP", null)))
                        .build()) {
            return formatter.compute(code, new File("temp.java"));
        } catch (Exception e) {
            System.err.println("WARNING: Formatting failed, using unformatted code");
            return code;
        }
    }

    private static void deleteRecursively(Path path) throws IOException {
        if (Files.isDirectory(path)) {
            try (var stream = Files.list(path)) {
                stream.forEach(
                        child -> {
                            try {
                                deleteRecursively(child);
                            } catch (IOException e) {
                                System.err.println("Warning: Failed to delete " + child + ": " + e);
                            }
                        });
            }
        }
        Files.deleteIfExists(path);
    }
}
