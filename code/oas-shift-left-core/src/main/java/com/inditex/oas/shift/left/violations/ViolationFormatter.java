package com.inditex.oas.shift.left.violations;

import com.inditex.oas.shift.left.rules.RequirementLevel;
import com.inditex.oas.shift.left.standards.ValidationScore;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/** Formats violations deterministically for terminal output and CI/CD JSON reports. */
public final class ViolationFormatter {

    private static final Comparator<Violation> VIOLATION_ORDER =
            Comparator.comparing((Violation v) -> v.level().ordinal())
                    .thenComparing(Violation::ruleName, Comparator.nullsLast(String::compareTo))
                    .thenComparing(Violation::location, Comparator.nullsLast(String::compareTo));

    private ViolationFormatter() {}

    /** Format violations grouped deterministically by rule. */
    public static String format(List<Violation> violations) {
        return format(violations, Map.of(), null, null);
    }

    /** Format violations grouped by rule, including any documented exception justifications. */
    public static String format(List<Violation> violations, Map<String, String> justifications) {
        return format(violations, justifications, null, null);
    }

    /**
     * Format violations with optional {@link ValidationScore}, spec source, and documented
     * justifications.
     */
    public static String format(
            List<Violation> violations,
            Map<String, String> justifications,
            ValidationScore score,
            String specSource) {
        if (violations.isEmpty()) {
            return "No violations found";
        }

        var sorted = violations.stream().sorted(VIOLATION_ORDER).toList();
        var output = new StringBuilder();
        output.append("OAS<< Validation Violations");
        if (specSource != null && !specSource.isBlank()) {
            output.append(" — ").append(specSource);
        }
        output.append("\n");
        if (score != null) {
            output.append(
                            String.format(
                                    "Score: %.2f / 100 (Grade %s) | %d MUST errors, %d SHOULD"
                                            + " warnings",
                                    score.score(),
                                    score.grade().label(),
                                    score.errors(),
                                    score.warnings()))
                    .append("\n");
        }
        output.append("\n");

        var byRule =
                sorted.stream()
                        .collect(
                                Collectors.groupingBy(
                                        Violation::ruleName,
                                        LinkedHashMap::new,
                                        Collectors.toList()));

        for (var entry : byRule.entrySet()) {
            output.append(formatRule(entry.getKey(), entry.getValue()));
            output.append("\n");
        }

        output.append(
                        String.format(
                                "Found %d violations across %d rules.",
                                sorted.size(), byRule.size()))
                .append("\n");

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
        var first = violations.getFirst();

        sb.append("Rule: [")
                .append(first.level().name())
                .append("] ")
                .append(ruleName)
                .append("\n");
        sb.append("Description: ").append(first.ruleDescription()).append("\n\n");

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

    /** Format violations as a structured JSON object for CI/CD integrations. */
    public static String formatJson(List<Violation> violations) {
        return formatJson(violations, null);
    }

    /** Format a {@link ValidationScore} (including score, grade, and violations) as JSON. */
    public static String formatJson(ValidationScore score) {
        return formatJson(score.violations(), score);
    }

    /** Format violations as a SARIF 2.1.0 JSON report for GitHub Code Scanning. */
    public static String formatSarif(List<Violation> violations) {
        return formatSarif(violations, "openapi.yml");
    }

    /** Format a {@link ValidationScore} as a SARIF 2.1.0 JSON report for GitHub Code Scanning. */
    public static String formatSarif(ValidationScore score) {
        return formatSarif(score.violations(), "openapi.yml");
    }

    /** Format a {@link ValidationScore} as a SARIF 2.1.0 JSON report with explicit spec URI. */
    public static String formatSarif(ValidationScore score, String specUri) {
        return formatSarif(score.violations(), specUri);
    }

    /** Format violations as a SARIF 2.1.0 JSON report with explicit spec artifact URI. */
    public static String formatSarif(List<Violation> violations, String specUri) {
        var sorted = violations.stream().sorted(VIOLATION_ORDER).toList();
        var artifactUri = (specUri == null || specUri.isBlank()) ? "openapi.yml" : specUri;
        var rulesById = new LinkedHashMap<String, Violation>();
        for (var v : sorted) {
            rulesById.putIfAbsent(v.ruleName(), v);
        }

        var sb = new StringBuilder();
        sb.append("{\n");
        sb.append("  \"$schema\": \"https://json.schemastore.org/sarif-2.1.0.json\",\n");
        sb.append("  \"version\": \"2.1.0\",\n");
        sb.append("  \"runs\": [\n");
        sb.append("    {\n");
        sb.append("      \"tool\": {\n");
        sb.append("        \"driver\": {\n");
        sb.append("          \"name\": \"OAS<< (oas-shift-left)\",\n");
        sb.append("          \"rules\": [");
        if (!rulesById.isEmpty()) {
            sb.append("\n");
            var idx = 0;
            for (var entry : rulesById.entrySet()) {
                var ruleSample = entry.getValue();
                sb.append("            {\n");
                sb.append("              \"id\": ")
                        .append(jsonString(entry.getKey()))
                        .append(",\n");
                sb.append("              \"shortDescription\": { \"text\": ")
                        .append(jsonString(ruleSample.ruleDescription()))
                        .append(" },\n");
                sb.append("              \"defaultConfiguration\": { \"level\": ")
                        .append(jsonString(sarifLevel(ruleSample.level())))
                        .append(" }\n");
                sb.append(++idx < rulesById.size() ? "            },\n" : "            }\n");
            }
            sb.append("          ");
        }
        sb.append("]\n");
        sb.append("        }\n");
        sb.append("      },\n");
        sb.append("      \"results\": [");
        if (!sorted.isEmpty()) {
            sb.append("\n");
            for (var i = 0; i < sorted.size(); i++) {
                var v = sorted.get(i);
                var message =
                        v.suggestion() != null && !v.suggestion().isBlank()
                                ? v.ruleDescription() + " — " + v.suggestion()
                                : v.ruleDescription();
                sb.append("        {\n");
                sb.append("          \"ruleId\": ").append(jsonString(v.ruleName())).append(",\n");
                sb.append("          \"level\": ")
                        .append(jsonString(sarifLevel(v.level())))
                        .append(",\n");
                sb.append("          \"message\": { \"text\": ")
                        .append(jsonString(message))
                        .append(" },\n");
                sb.append("          \"locations\": [\n");
                sb.append("            {\n");
                sb.append("              \"physicalLocation\": {\n");
                sb.append("                \"artifactLocation\": { \"uri\": ")
                        .append(jsonString(artifactUri))
                        .append(" }");
                if (v.lineNumber() != null && v.lineNumber() > 0) {
                    sb.append(",\n                \"region\": { \"startLine\": ")
                            .append(v.lineNumber())
                            .append(" }\n");
                } else {
                    sb.append("\n");
                }
                sb.append("              },\n");
                sb.append("              \"logicalLocations\": [{ \"fullyQualifiedName\": ")
                        .append(jsonString(v.location()))
                        .append(" }]\n");
                sb.append("            }\n");
                sb.append("          ]\n");
                sb.append(i < sorted.size() - 1 ? "        },\n" : "        }\n");
            }
            sb.append("      ");
        }
        sb.append("]\n");
        sb.append("    }\n");
        sb.append("  ]\n");
        sb.append("}");
        return sb.toString();
    }

    private static String sarifLevel(RequirementLevel level) {
        return switch (level) {
            case MUST -> "error";
            case SHOULD -> "warning";
            case MAY -> "note";
        };
    }

    private static String formatJson(List<Violation> violations, ValidationScore score) {
        var sorted = violations.stream().sorted(VIOLATION_ORDER).toList();
        var sb = new StringBuilder();
        sb.append("{\n");
        if (score != null) {
            sb.append("  \"score\": ").append(score.score()).append(",\n");
            sb.append("  \"grade\": ").append(jsonString(score.grade().label())).append(",\n");
            sb.append("  \"errors\": ").append(score.errors()).append(",\n");
            sb.append("  \"warnings\": ").append(score.warnings()).append(",\n");
        }
        sb.append("  \"violationCount\": ").append(sorted.size()).append(",\n");
        sb.append("  \"violations\": [");
        if (!sorted.isEmpty()) {
            sb.append("\n");
            for (var i = 0; i < sorted.size(); i++) {
                var v = sorted.get(i);
                sb.append("    {\n");
                sb.append("      \"level\": ").append(jsonString(v.level().name())).append(",\n");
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
                sb.append(i < sorted.size() - 1 ? "    },\n" : "    }\n");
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
        var escaped = new StringBuilder(value.length() + 8);
        escaped.append('"');
        for (var i = 0; i < value.length(); i++) {
            var ch = value.charAt(i);
            switch (ch) {
                case '\\' -> escaped.append("\\\\");
                case '"' -> escaped.append("\\\"");
                case '\b' -> escaped.append("\\b");
                case '\f' -> escaped.append("\\f");
                case '\n' -> escaped.append("\\n");
                case '\r' -> escaped.append("\\r");
                case '\t' -> escaped.append("\\t");
                default -> {
                    if (ch < 0x20) {
                        escaped.append(String.format("\\u%04x", (int) ch));
                    } else {
                        escaped.append(ch);
                    }
                }
            }
        }
        escaped.append('"');
        return escaped.toString();
    }
}
