package org.acme.openapi.cli;

import java.io.File;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.stream.Collectors;
import org.acme.openapi.cli.config.ConfigLoader;
import org.acme.openapi.cli.config.ValidationConfig;
import org.acme.openapi.cli.formatters.HtmlFormatter;
import org.acme.openapi.cli.formatters.JsonFormatter;
import org.acme.openapi.cli.formatters.TextFormatter;
import org.acme.openapi.cli.formatters.ViolationFormatter;
import org.acme.openapi.standards.OpenApiStandards;
import org.acme.openapi.violations.OpenApiValidationException;
import org.acme.openapi.violations.Violation;
import picocli.CommandLine.Command;
import picocli.CommandLine.Option;
import picocli.CommandLine.Parameters;

/**
 * Validate command for OpenAPI specification validation.
 *
 * <p>Validates an OpenAPI specification file against all configured standards and reports
 * violations.
 */
@Command(
        name = "validate",
        description = "Validate an OpenAPI specification file",
        mixinStandardHelpOptions = true)
public class ValidateCommand implements Callable<Integer> {

    @Parameters(index = "0", description = "OpenAPI specification file (YAML or JSON)")
    private File specFile;

    @Option(
            names = {"-f", "--format"},
            description = "Output format: text (default), json, html",
            defaultValue = "text")
    private String format;

    @Option(
            names = {"-o", "--output"},
            description = "Output file (default: stdout)")
    private File outputFile;

    @Option(
            names = {"-c", "--config"},
            description = "Configuration file for custom rules")
    private File configFile;

    @Option(
            names = {"--fail-on-warnings"},
            description = "Fail validation on SHOULD violations (default: fail only on MUST)",
            defaultValue = "false")
    private boolean failOnWarnings;

    @Option(
            names = {"--no-color"},
            description = "Disable colored output",
            defaultValue = "false")
    private boolean noColor;

    @Override
    public Integer call() {
        try {
            // Validate spec file exists
            if (!specFile.exists()) {
                System.err.println("❌ Error: File not found: " + specFile.getAbsolutePath());
                return 1;
            }

            if (!specFile.canRead()) {
                System.err.println("❌ Error: Cannot read file: " + specFile.getAbsolutePath());
                return 1;
            }

            // Print validation start message
            if ("text".equals(format) && outputFile == null) {
                System.out.println("🔍 Validating: " + specFile.getName());
                System.out.println();
            }

            // Run validation
            var violations = runValidation();

            // Format and output results
            var formatter = getFormatter();
            var output = formatter.format(violations, specFile.getName());

            if (outputFile != null) {
                java.nio.file.Files.writeString(outputFile.toPath(), output);
                System.out.println("✅ Report written to: " + outputFile.getAbsolutePath());
            } else {
                System.out.println(output);
            }

            // Determine exit code
            return determineExitCode(violations);

        } catch (OpenApiValidationException e) {
            // Validation failed - this is expected for invalid specs
            var violations = e.getViolations();

            try {
                var formatter = getFormatter();
                var output = formatter.format(violations, specFile.getName());

                if (outputFile != null) {
                    java.nio.file.Files.writeString(outputFile.toPath(), output);
                } else {
                    System.out.println(output);
                }
            } catch (Exception formatEx) {
                System.err.println("❌ Error formatting violations: " + formatEx.getMessage());
            }

            return determineExitCode(violations);

        } catch (Exception e) {
            System.err.println("❌ Error: " + e.getMessage());
            if (System.getenv("DEBUG") != null) {
                e.printStackTrace(System.err);
            }
            return 2; // System error
        }
    }

    private List<Violation> runValidation() {
        // Load configuration
        var config = loadConfiguration();

        // Run all standard validations
        try {
            OpenApiStandards.from(specFile.getAbsolutePath())
                    // Phase 1: Structural Standards
                    .checkResourceNaming()
                    .collectionsMustUsePluralNouns()
                    .checkResourceNaming()
                    .pathSegmentsMustUseKebabCase()
                    .checkVersioning()
                    .checkResourceNesting()
                    .maximumDepth(3)
                    .checkSchema()
                    .allSchemasNamed()
                    // Phase 2: Operational Standards
                    .checkHttpMethods()
                    .getMustBeSafeAndIdempotent()
                    .checkHttpMethods()
                    .postCreationReturns201WithLocation()
                    .checkHttpMethods()
                    .deleteMustBeIdempotent()
                    .checkHttpMethods()
                    .putMustReplaceEntireResource()
                    .checkHttpMethods()
                    .patchMustBePartialUpdate()
                    .checkStatusCodes()
                    .rateLimitMustIncludeRetryAfter()
                    .checkStatusCodes()
                    .serviceUnavailableMustIncludeRetryAfter()
                    .checkErrorFormat()
                    .allErrorResponsesUseStandardSchema()
                    .checkErrorFormat()
                    .validationErrorsIncludeFieldDetails()
                    .checkPagination()
                    .collectionsSupportPagination()
                    .checkPagination()
                    .cursorPaginationIncludesNextCursor()
                    .checkPagination()
                    .offsetPaginationIncludesTotal()
                    .checkSorting()
                    .usesSortParameter()
                    .checkIdempotency()
                    .mutationOperationsIncludeIdempotencyKey()
                    .checkIdempotency()
                    .idempotentOperationsDocumented()
                    .checkIdempotency()
                    .postCreationSupportsIdempotency()
                    .checkBulkOperations()
                    .bulkOperationsSupported()
                    .checkBulkOperations()
                    .bulkRequestsHaveLimits()
                    .checkBulkOperations()
                    .bulkResponsesIncludeItemResults()
                    .checkBulkOperations()
                    .bulkOperationsSupportPartialSuccess()
                    // Phase 3: Documentation
                    .checkDocumentation()
                    .infoObjectComplete()
                    .checkDocumentation()
                    .allOperationsHaveDescriptions()
                    .checkDocumentation()
                    .allOperationsHaveOperationId()
                    .checkDocumentation()
                    .allSchemaPropertiesHaveDescriptions()
                    .checkFiltering()
                    .allFilterParametersDocumented()
                    .checkHateoas()
                    .includesLinkRelations()
                    .checkHateoas()
                    .linksFollowRFC8288()
                    .checkHateoas()
                    .paginationIncludesLinkRelations()
                    // Phase 4: Security
                    .checkSecurity()
                    .allEndpointsRequireAuthByDefault()
                    .checkSecurity()
                    .productionServersMustUseHttps()
                    .checkSecurity()
                    .noBasicAuthOverHttp()
                    .checkSecurity()
                    .noSensitiveDataInUrls()
                    .checkCors()
                    .noWildcardOriginWithCredentials()
                    .checkWebhook()
                    .webhookSecurityValidation()
                    .checkCallback()
                    .callbackSchemaValidation()
                    .validate();

            // No violations - return empty list
            return List.of();

        } catch (OpenApiValidationException e) {
            // Filter violations based on configuration
            return filterViolations(e.getViolations(), config);
        }
    }

    private ValidationConfig loadConfiguration() {
        if (configFile != null) {
            // Load from specified config file
            try {
                return ConfigLoader.loadFromFile(configFile);
            } catch (Exception e) {
                System.err.println(
                        "⚠️  Warning: Failed to load config from "
                                + configFile
                                + ": "
                                + e.getMessage());
                System.err.println("    Using default configuration");
                return new ValidationConfig();
            }
        } else {
            // Load from default locations
            return ConfigLoader.loadConfig();
        }
    }

    private List<Violation> filterViolations(List<Violation> violations, ValidationConfig config) {
        return violations.stream()
                .filter(v -> config.isRuleEnabled(v.ruleName()))
                .collect(Collectors.toList());
    }

    private ViolationFormatter getFormatter() {
        return switch (format.toLowerCase()) {
            case "json" -> new JsonFormatter();
            case "html" -> new HtmlFormatter();
            default -> new TextFormatter(noColor);
        };
    }

    private int determineExitCode(List<Violation> violations) {
        if (violations.isEmpty()) {
            return 0; // Success
        }

        // Load config to check if failOnWarnings is set
        var config = loadConfiguration();
        var shouldFailOnWarnings = failOnWarnings || config.isFailOnWarnings();

        // Check if any MUST violations exist
        var hasMustViolations =
                violations.stream()
                        .anyMatch(
                                v ->
                                        v.ruleDescription().contains("MUST")
                                                || v.ruleDescription().contains("must"));

        if (hasMustViolations) {
            return 1; // Fail on MUST violations
        }

        // Only SHOULD violations
        if (shouldFailOnWarnings) {
            return 1; // Fail on warnings if requested
        }

        return 0; // Success with warnings
    }
}
