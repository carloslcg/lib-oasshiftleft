package org.acme.openapi.cli;

import static com.github.stefanbirkner.systemlambda.SystemLambda.tapSystemOut;
import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import picocli.CommandLine;

class OpenApiStandardsCliTest {

    @Test
    void shouldExecuteCall() throws Exception {
        // Test call() which shows usage
        String stdout =
                tapSystemOut(
                        () -> {
                            int exitCode = new CommandLine(new OpenApiStandardsCli()).execute();
                            assertThat(exitCode).isZero();
                        });
        assertThat(stdout).contains("Usage: openapi-standards");
    }

    @Test
    void shouldExecuteHelp() throws Exception {
        String stdout =
                tapSystemOut(
                        () -> {
                            int exitCode =
                                    new CommandLine(new OpenApiStandardsCli()).execute("--help");
                            assertThat(exitCode).isZero();
                        });
        assertThat(stdout).contains("Usage: openapi-standards");
    }

    @Test
    void shouldCreateInstance() {
        // Just for coverage of the implicit/explicit constructor
        assertThat(new OpenApiStandardsCli()).isNotNull();
    }
}
