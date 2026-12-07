package org.acme.openapi.violations;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/** Formats violations for display in test output. */
public final class ViolationFormatter {

    private ViolationFormatter() {}

    /**
     * Format violations grouped by rule.
     *
     * @param violations List of violations to format
     * @return Formatted multi-line string
     */
    public static String format(List<Violation> violations) {
        return format(violations, Map.of());
    }

    /**
     * Format violations grouped by rule, including any documented exception justifications.
     *
     * @param violations List of violations to format
     * @param justifications Map of rule name to documented justification
     * @return Formatted multi-line string
     */
    public static String format(List<Violation> violations, Map<String, String> justifications) {
        if (violations.isEmpty()) {
            return "✅ No violations found";
        }

        var output = new StringBuilder();
        output.append("❌ OpenAPI Standards Violations\n\n");

        var byRule = violations.stream().collect(Collectors.groupingBy(Violation::ruleName));

        for (var entry : byRule.entrySet()) {
            var ruleName = entry.getKey();
            var ruleViolations = entry.getValue();

            output.append(formatRule(ruleName, ruleViolations));
            output.append("\n");
        }

        output.append(
                String.format(
                        "Found %d violations across %d rules.\n",
                        violations.size(), byRule.size()));

        if (justifications != null && !justifications.isEmpty()) {
            output.append("\nDocumented Exceptions:\n");
            for (var entry : justifications.entrySet()) {
                output.append("- ")
                        .append(entry.getKey())
                        .append(": ")
                        .append(entry.getValue())
                        .append("\n");
            }
        }

        return output.toString();
    }

    private static String formatRule(String ruleName, List<Violation> violations) {
        var sb = new StringBuilder();

        // Rule header
        sb.append("Rule: ").append(ruleName).append("()\n");

        // Rule description (from first violation)
        if (!violations.isEmpty()) {
            sb.append("Description: ").append(violations.get(0).ruleDescription()).append("\n");
        }

        sb.append("\n");

        // Individual violations
        for (var i = 0; i < violations.size(); i++) {
            var v = violations.get(i);
            var isLast = (i == violations.size() - 1);

            var prefix = isLast ? "└─" : "├─";
            sb.append(prefix).append(" Location: ").append(v.location());

            if (v.lineNumber() != null) {
                sb.append(" (line ").append(v.lineNumber()).append(")");
            }
            sb.append("\n");

            var indent = isLast ? "   " : "│  ";

            if (v.actualValue() != null) {
                sb.append(indent).append("Actual: ").append(v.actualValue()).append("\n");
            }

            if (v.expectedValue() != null) {
                sb.append(indent).append("Expected: ").append(v.expectedValue()).append("\n");
            }

            if (v.suggestion() != null) {
                sb.append(indent).append("Suggestion: ").append(v.suggestion()).append("\n");
            }

            if (!isLast) {
                sb.append("│\n");
            }
        }

        return sb.toString();
    }

    /**
     * Format violations as a structured JSON object for CI/CD integrations.
     *
     * @param violations List of violations to format
     * @return JSON string containing violationCount and violations array
     */
    public static String formatJson(List<Violation> violations) {
        var sb = new StringBuilder();
        sb.append("{\n");
        sb.append("  \"violationCount\": ").append(violations.size()).append(",\n");
        sb.append("  \"violations\": [");
        if (!violations.isEmpty()) {
            sb.append("\n");
            for (int i = 0; i < violations.size(); i++) {
                var v = violations.get(i);
                sb.append("    {\n");
                sb.append("      \"ruleName\": ").append(jsonString(v.ruleName())).append(",\n");
                sb.append("      \"ruleDescription\": ")
                        .append(jsonString(v.ruleDescription()))
                        .append(",\n");
                sb.append("      \"location\": ").append(jsonString(v.location())).append(",\n");
                sb.append("      \"lineNumber\": ").append(v.lineNumber()).append(",\n");
                sb.append("      \"actualValue\": ")
                        .append(jsonString(v.actualValue()))
                        .append(",\n");
                sb.append("      \"expectedValue\": ")
                        .append(jsonString(v.expectedValue()))
                        .append(",\n");
                sb.append("      \"suggestion\": ").append(jsonString(v.suggestion())).append("\n");
                sb.append(i < violations.size() - 1 ? "    },\n" : "    }\n");
            }
            sb.append("  ");
        }
        sb.append("]\n}");
        return sb.toString();
    }

    private static String jsonString(String value) {
        if (value == null) {
            return "null";
        }
        var escaped =
                value.replace("\\", "\\\\")
                        .replace("\"", "\\\"")
                        .replace("\n", "\\n")
                        .replace("\r", "\\r")
                        .replace("\t", "\\t");
        return "\"" + escaped + "\"";
    }
}
