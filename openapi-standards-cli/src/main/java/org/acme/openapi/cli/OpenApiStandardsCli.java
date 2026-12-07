package org.acme.openapi.cli;

import java.util.concurrent.Callable;
import picocli.CommandLine;
import picocli.CommandLine.Command;

/**
 * Main entry point for OpenAPI Standards CLI.
 *
 * <p>Command-line tool for validating OpenAPI specifications against industry standards.
 *
 * <p>Usage:
 *
 * <pre>
 * # Validate a spec
 * openapi-standards validate api.yaml
 *
 * # JSON output
 * openapi-standards validate api.yaml --format json
 *
 * # Generate HTML report
 * openapi-standards validate api.yaml --report violations.html
 * </pre>
 */
@Command(
        name = "openapi-standards",
        description = "Validate OpenAPI specifications against industry standards",
        version = "1.0.0",
        mixinStandardHelpOptions = true,
        subcommands = {ValidateCommand.class})
public class OpenApiStandardsCli implements Callable<Integer> {

    public static void main(String[] args) {
        var exitCode = new CommandLine(new OpenApiStandardsCli()).execute(args);
        System.exit(exitCode);
    }

    @Override
    public Integer call() {
        // Show help when no subcommand provided
        CommandLine.usage(this, System.out);
        return 0;
    }
}
