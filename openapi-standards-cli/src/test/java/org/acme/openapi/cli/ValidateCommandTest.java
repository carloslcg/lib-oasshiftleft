package org.acme.openapi.cli;

import static com.github.stefanbirkner.systemlambda.SystemLambda.tapSystemErr;
import static com.github.stefanbirkner.systemlambda.SystemLambda.tapSystemOut;
import static org.assertj.core.api.Assertions.assertThat;

import java.io.File;
import java.nio.file.Path;
import java.util.Objects;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import picocli.CommandLine;

class ValidateCommandTest {

    private CommandLine cmd;
    private ValidateCommand validateCommand;

    @BeforeEach
    void setUp() {
        validateCommand = new ValidateCommand();
        cmd = new CommandLine(validateCommand);
    }

    @Test
    void shouldReturnErrorIfFileNotFound() throws Exception {
        String stderr =
                tapSystemErr(
                        () -> {
                            int exitCode = cmd.execute("non-existent.yaml");
                            assertThat(exitCode).isEqualTo(1);
                        });
        assertThat(stderr).contains("Error: File not found");
    }

    @Test
    void shouldValidateCompliantSpec() throws Exception {
        String specPath = getResourcePath("petstore-api.yaml");

        String stdout =
                tapSystemOut(
                        () -> {
                            int exitCode = cmd.execute(specPath);
                            assertThat(exitCode).isZero();
                        });

        assertThat(stdout).contains("Validating: petstore-api.yaml").contains("Warnings (SHOULD)");
    }

    @Test
    void shouldReturnErrorForViolations() throws Exception {
        String specPath = getResourcePath("ecommerce-api-violations.yaml");

        String stdout =
                tapSystemOut(
                        () -> {
                            int exitCode = cmd.execute(specPath);
                            assertThat(exitCode).isEqualTo(1);
                        });

        assertThat(stdout).contains("MUST").contains("Validation Failed");
    }

    @Test
    void shouldOutputJsonFormat() throws Exception {
        String specPath = getResourcePath("petstore-api.yaml");

        String stdout =
                tapSystemOut(
                        () -> {
                            int exitCode = cmd.execute("-f", "json", specPath);
                            assertThat(exitCode).isZero();
                        });

        assertThat(stdout).contains("\"valid\": false").contains("\"severity\": \"warning\"");
    }

    @Test
    void shouldOutputHtmlFormat() throws Exception {
        String specPath = getResourcePath("petstore-api.yaml");

        String stdout =
                tapSystemOut(
                        () -> {
                            int exitCode = cmd.execute("-f", "html", specPath);
                            assertThat(exitCode).isZero();
                        });

        assertThat(stdout).contains("<html").contains("OpenAPI Validation Report");
    }

    @Test
    void shouldWriteToFile(@TempDir Path tempDir) throws Exception {
        String specPath = getResourcePath("petstore-api.yaml");
        File outputFile = tempDir.resolve("report.txt").toFile();

        String stdout =
                tapSystemOut(
                        () -> {
                            int exitCode =
                                    cmd.execute("-o", outputFile.getAbsolutePath(), specPath);
                            assertThat(exitCode).isZero();
                        });

        assertThat(stdout).contains("Report written to");
        assertThat(outputFile)
                .exists()
                .content()
                .contains("Validation Failed") // It fails because it has warnings, but exit code 0
                // because no MUST
                .contains("petstore-api.yaml");
    }

    @Test
    void shouldHandleFailOnWarnings() throws Exception {
        // petstore-api.yaml has only warnings (SHOULD) but no MUST violations
        String specPath = getResourcePath("petstore-api.yaml");
        int exitCode = cmd.execute("--fail-on-warnings", specPath);
        assertThat(exitCode).isEqualTo(1); // Fails because warnings exist and flag is set
    }

    @Test
    void shouldLoadCustomConfig() throws Exception {
        String specPath = getResourcePath("ecommerce-api-violations.yaml");
        String configPath = getResourcePath("test-config.yaml");

        String stdout =
                tapSystemOut(
                        () -> {
                            // Using config that disables some rules
                            int exitCode = cmd.execute("-c", configPath, specPath);
                            assertThat(exitCode).isEqualTo(1);
                        });

        // The number of violations should be less than without config
        assertThat(stdout).contains("Found:").doesNotContain("pathSegmentsMustUseKebabCase");
    }

    @Test
    void shouldHandleSystemError() throws Exception {
        // Force a system error by providing a directory instead of a file
        // where a file is expected for reading content
        File dir = new File(System.getProperty("java.io.tmpdir"));

        String stderr =
                tapSystemErr(
                        () -> {
                            int exitCode = cmd.execute(dir.getAbsolutePath());
                            assertThat(exitCode).isEqualTo(2); // System error
                        });
        assertThat(stderr).contains("Error:");
    }

    private String getResourcePath(String resourceName) {
        return Objects.requireNonNull(getClass().getClassLoader().getResource(resourceName))
                .getPath();
    }
}
