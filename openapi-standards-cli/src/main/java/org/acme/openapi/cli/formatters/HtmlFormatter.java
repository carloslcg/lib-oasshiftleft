package org.acme.openapi.cli.formatters;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.acme.openapi.violations.Violation;

/** Formats violations as an HTML report. */
public class HtmlFormatter implements ViolationFormatter {

    @Override
    public String format(List<Violation> violations, String specFileName) {
        if (violations.isEmpty()) {
            return generateSuccessReport(specFileName);
        }

        return generateViolationReport(violations, specFileName);
    }

    private String generateSuccessReport(String specFileName) {
        return """
            <!DOCTYPE html>
            <html lang="en">
            <head>
                <meta charset="UTF-8">
                <meta name="viewport" content="width=device-width, initial-scale=1.0">
                <title>OpenAPI Validation Report - Pass</title>
                <style>%s</style>
            </head>
            <body>
                <div class="container">
                    <div class="header success">
                        <h1>✅ Validation Passed</h1>
                        <div class="file-info">%s</div>
                    </div>
                    <div class="summary success-summary">
                        <p>No violations found - specification follows all OpenAPI standards</p>
                        <div class="timestamp">Generated: %s</div>
                    </div>
                </div>
            </body>
            </html>
            """
                .formatted(getStyles(), escapeHtml(specFileName), getCurrentTimestamp());
    }

    private String generateViolationReport(List<Violation> violations, String specFileName) {
        Map<String, List<Violation>> byLevel =
                violations.stream()
                        .collect(
                                Collectors.groupingBy(
                                        v ->
                                                v.ruleDescription().toUpperCase().contains("MUST")
                                                        ? "MUST"
                                                        : "SHOULD"));

        int criticalCount = byLevel.getOrDefault("MUST", List.of()).size();
        int warningCount = byLevel.getOrDefault("SHOULD", List.of()).size();

        StringBuilder html = new StringBuilder();
        html.append(getHtmlHeader(specFileName));

        // Summary
        html.append("<div class=\"summary\">");
        html.append(String.format("<h2>Found %d violation(s)</h2>", criticalCount + warningCount));
        if (criticalCount > 0) {
            html.append(
                    String.format(
                            "<div class=\"stat critical\">%d Critical (MUST)</div>",
                            criticalCount));
        }
        if (warningCount > 0) {
            html.append(
                    String.format(
                            "<div class=\"stat warning\">%d Warnings (SHOULD)</div>",
                            warningCount));
        }
        html.append("</div>");

        // Critical violations
        if (byLevel.containsKey("MUST")) {
            html.append(
                    "<div class=\"section\"><h2>🚨 Critical Violations (MUST)</h2><p class=\"section-desc\">These violations break required standards</p>");
            byLevel.get("MUST").forEach(v -> html.append(formatViolationHtml(v, "critical")));
            html.append("</div>");
        }

        // Warnings
        if (byLevel.containsKey("SHOULD")) {
            html.append(
                    "<div class=\"section\"><h2>⚠️ Warnings (SHOULD)</h2><p class=\"section-desc\">These violations are recommendations</p>");
            byLevel.get("SHOULD").forEach(v -> html.append(formatViolationHtml(v, "warning")));
            html.append("</div>");
        }

        html.append(getHtmlFooter());

        return html.toString();
    }

    private String getHtmlHeader(String specFileName) {
        return """
            <!DOCTYPE html>
            <html lang="en">
            <head>
                <meta charset="UTF-8">
                <meta name="viewport" content="width=device-width, initial-scale=1.0">
                <title>OpenAPI Validation Report</title>
                <style>%s</style>
            </head>
            <body>
                <div class="container">
                    <div class="header">
                        <h1>❌ Validation Failed</h1>
                        <div class="file-info">%s</div>
                        <div class="timestamp">Generated: %s</div>
                    </div>
            """
                .formatted(getStyles(), escapeHtml(specFileName), getCurrentTimestamp());
    }

    private String getHtmlFooter() {
        return """
                </div>
            </body>
            </html>
            """;
    }

    private String formatViolationHtml(Violation v, String severity) {
        return """
            <div class="violation %s">
                <div class="violation-header">
                    <span class="rule-name">%s</span>
                    <span class="severity-badge">%s</span>
                </div>
                <div class="violation-desc">%s</div>
                <div class="violation-details">
                    <div class="detail"><strong>Location:</strong> <code>%s</code></div>
                    <div class="detail"><strong>Problem:</strong> %s</div>
                    %s
                    %s
                </div>
            </div>
            """
                .formatted(
                        severity,
                        escapeHtml(v.ruleName()),
                        severity.equals("critical") ? "MUST" : "SHOULD",
                        escapeHtml(v.ruleDescription()),
                        escapeHtml(v.location()),
                        escapeHtml(v.actualValue()),
                        v.expectedValue() != null && !v.expectedValue().isEmpty()
                                ? "<div class=\"detail\"><strong>Expected:</strong> "
                                        + escapeHtml(v.expectedValue())
                                        + "</div>"
                                : "",
                        v.suggestion() != null && !v.suggestion().isEmpty()
                                ? "<div class=\"detail suggestion\"><strong>💡 Fix:</strong> "
                                        + escapeHtml(v.suggestion())
                                        + "</div>"
                                : "");
    }

    private String getStyles() {
        return """
            body {
                font-family: -apple-system, BlinkMacSystemFont, 'Segoe UI', Roboto, Oxygen, Ubuntu, sans-serif;
                margin: 0;
                padding: 20px;
                background: #f5f5f5;
                color: #333;
            }
            .container {
                max-width: 1200px;
                margin: 0 auto;
                background: white;
                border-radius: 8px;
                box-shadow: 0 2px 8px rgba(0,0,0,0.1);
            }
            .header {
                background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
                color: white;
                padding: 30px;
                border-radius: 8px 8px 0 0;
            }
            .header.success {
                background: linear-gradient(135deg, #11998e 0%, #38ef7d 100%);
            }
            .header h1 {
                margin: 0 0 10px 0;
                font-size: 32px;
            }
            .file-info {
                font-size: 14px;
                opacity: 0.9;
            }
            .timestamp {
                font-size: 12px;
                opacity: 0.8;
                margin-top: 10px;
            }
            .summary {
                padding: 30px;
                border-bottom: 1px solid #eee;
            }
            .success-summary {
                padding: 40px;
                text-align: center;
                font-size: 18px;
                color: #11998e;
            }
            .summary h2 {
                margin: 0 0 20px 0;
                color: #333;
            }
            .stat {
                display: inline-block;
                padding: 10px 20px;
                margin: 5px;
                border-radius: 4px;
                font-weight: 600;
            }
            .stat.critical {
                background: #fee;
                color: #c00;
            }
            .stat.warning {
                background: #ffc;
                color: #c90;
            }
            .section {
                padding: 30px;
                border-bottom: 1px solid #eee;
            }
            .section h2 {
                margin: 0 0 10px 0;
                font-size: 24px;
            }
            .section-desc {
                color: #666;
                margin-bottom: 20px;
            }
            .violation {
                background: #f9f9f9;
                border-left: 4px solid #ddd;
                padding: 20px;
                margin: 15px 0;
                border-radius: 4px;
            }
            .violation.critical {
                border-left-color: #c00;
                background: #fff5f5;
            }
            .violation.warning {
                border-left-color: #c90;
                background: #fffef5;
            }
            .violation-header {
                display: flex;
                justify-content: space-between;
                align-items: center;
                margin-bottom: 10px;
            }
            .rule-name {
                font-weight: 600;
                font-size: 16px;
                color: #333;
            }
            .severity-badge {
                font-size: 11px;
                padding: 4px 8px;
                border-radius: 3px;
                font-weight: 600;
                text-transform: uppercase;
            }
            .critical .severity-badge {
                background: #c00;
                color: white;
            }
            .warning .severity-badge {
                background: #c90;
                color: white;
            }
            .violation-desc {
                color: #666;
                margin-bottom: 15px;
                line-height: 1.5;
            }
            .violation-details {
                font-size: 14px;
            }
            .detail {
                margin: 8px 0;
                line-height: 1.6;
            }
            .detail strong {
                color: #333;
                min-width: 100px;
                display: inline-block;
            }
            .detail.suggestion {
                background: #f0f8f0;
                padding: 10px;
                border-radius: 4px;
                margin-top: 10px;
                color: #2c6e2c;
            }
            code {
                background: #f4f4f4;
                padding: 2px 6px;
                border-radius: 3px;
                font-family: 'Monaco', 'Courier New', monospace;
                font-size: 13px;
            }
            """;
    }

    private String escapeHtml(String text) {
        if (text == null) {
            return "";
        }
        return text.replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;")
                .replace("'", "&#39;");
    }

    private String getCurrentTimestamp() {
        return LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
    }
}
