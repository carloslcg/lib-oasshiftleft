package org.acme.openapi.violations;

import java.util.List;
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
        if (violations.isEmpty()) {
            return "✅ No violations found";
        }

        var output = new StringBuilder();
        output.append("❌ OpenAPI Standards Violations\n\n");

        // Group by rule name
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
}
