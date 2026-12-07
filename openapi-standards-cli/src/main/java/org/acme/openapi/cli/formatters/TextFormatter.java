package org.acme.openapi.cli.formatters;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.acme.openapi.violations.Violation;

/** Formats violations as human-readable text with optional colors. */
public class TextFormatter implements ViolationFormatter {

    private final boolean useColors;

    // ANSI color codes
    private static final String RESET = "\u001B[0m";
    private static final String RED = "\u001B[31m";
    private static final String GREEN = "\u001B[32m";
    private static final String YELLOW = "\u001B[33m";
    private static final String BLUE = "\u001B[34m";
    private static final String GRAY = "\u001B[90m";
    private static final String BOLD = "\u001B[1m";

    public TextFormatter(boolean noColor) {
        this.useColors = !noColor;
    }

    @Override
    public String format(List<Violation> violations, String specFileName) {
        if (violations.isEmpty()) {
            return formatSuccess(specFileName);
        }

        return formatViolations(violations, specFileName);
    }

    private String formatSuccess(String specFileName) {
        StringBuilder sb = new StringBuilder();

        sb.append(color(GREEN, "✅ Validation Passed\n"));
        sb.append(color(GRAY, "   File: ")).append(specFileName).append("\n");
        sb.append(color(GRAY, "   No violations found - specification follows all standards\n"));

        return sb.toString();
    }

    private String formatViolations(List<Violation> violations, String specFileName) {
        StringBuilder sb = new StringBuilder();

        // Header
        sb.append(color(RED, "❌ Validation Failed\n"));
        sb.append(color(GRAY, "   File: ")).append(specFileName).append("\n");
        sb.append(color(GRAY, "   Found: "))
                .append(color(RED + BOLD, String.valueOf(violations.size())))
                .append(color(GRAY, " violation(s)\n\n"));

        // Group violations by severity
        Map<String, List<Violation>> byLevel =
                violations.stream()
                        .collect(
                                Collectors.groupingBy(
                                        v ->
                                                v.ruleDescription().toUpperCase().contains("MUST")
                                                        ? "MUST"
                                                        : "SHOULD"));

        // MUST violations (critical)
        if (byLevel.containsKey("MUST")) {
            sb.append(color(RED + BOLD, "🚨 Critical Violations (MUST)\n"));
            sb.append(color(GRAY, "   These violations break required standards\n\n"));

            int count = 1;
            for (Violation v : byLevel.get("MUST")) {
                sb.append(formatViolation(v, count++));
            }
        }

        // SHOULD violations (warnings)
        if (byLevel.containsKey("SHOULD")) {
            if (byLevel.containsKey("MUST")) {
                sb.append("\n");
            }
            sb.append(color(YELLOW + BOLD, "⚠️  Warnings (SHOULD)\n"));
            sb.append(color(GRAY, "   These violations are recommendations\n\n"));

            int count = 1;
            for (Violation v : byLevel.get("SHOULD")) {
                sb.append(formatViolation(v, count++));
            }
        }

        // Summary
        sb.append("\n");
        sb.append(color(BLUE, "━".repeat(70))).append("\n");
        sb.append(color(BOLD, "Summary:\n"));
        if (byLevel.containsKey("MUST")) {
            sb.append(color(RED, "  • " + byLevel.get("MUST").size() + " critical violations\n"));
        }
        if (byLevel.containsKey("SHOULD")) {
            sb.append(color(YELLOW, "  • " + byLevel.get("SHOULD").size() + " warnings\n"));
        }

        return sb.toString();
    }

    private String formatViolation(Violation v, int number) {
        StringBuilder sb = new StringBuilder();

        sb.append(color(BOLD, String.format("%d. ", number)));
        sb.append(color(BOLD, v.ruleName())).append("\n");

        sb.append(color(GRAY, "   ")).append(v.ruleDescription()).append("\n\n");

        sb.append(color(GRAY, "   Location:   ")).append(v.location()).append("\n");
        sb.append(color(GRAY, "   Problem:    ")).append(v.actualValue()).append("\n");

        if (v.expectedValue() != null && !v.expectedValue().isEmpty()) {
            sb.append(color(GRAY, "   Expected:   ")).append(v.expectedValue()).append("\n");
        }

        if (v.suggestion() != null && !v.suggestion().isEmpty()) {
            sb.append(color(GREEN, "   💡 Fix:     ")).append(v.suggestion()).append("\n");
        }

        sb.append("\n");

        return sb.toString();
    }

    private String color(String color, String text) {
        if (!useColors) {
            return text;
        }
        return color + text + RESET;
    }
}
