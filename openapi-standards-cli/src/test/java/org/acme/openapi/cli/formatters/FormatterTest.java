package org.acme.openapi.cli.formatters;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import org.acme.openapi.violations.Violation;
import org.junit.jupiter.api.Test;

class FormatterTest {

    @Test
    void shouldFormatJsonWithViolations() {
        JsonFormatter formatter = new JsonFormatter();
        List<Violation> violations =
                List.of(
                        new Violation(
                                "rule1",
                                "Rule MUST be followed",
                                "location",
                                "actual",
                                "expected",
                                "fix"));

        String output = formatter.format(violations, "test.yaml");
        assertThat(output)
                .contains("\"file\": \"test.yaml\"")
                .contains("\"rule\": \"rule1\"")
                .contains("\"severity\": \"error\"");
    }

    @Test
    void shouldFormatHtmlWithViolations() {
        HtmlFormatter formatter = new HtmlFormatter();
        List<Violation> violations =
                List.of(
                        new Violation(
                                "rule1",
                                "Rule MUST be followed",
                                "location",
                                "actual",
                                "expected",
                                "fix"),
                        new Violation(
                                "rule2",
                                "Rule SHOULD be followed",
                                "location2",
                                "actual2",
                                "expected2",
                                "fix2"));

        String output = formatter.format(violations, "test.yaml");
        assertThat(output)
                .contains("test.yaml")
                .contains("rule1")
                .contains("rule2")
                .contains("MUST")
                .contains("SHOULD");
    }

    @Test
    void shouldFormatHtmlEmpty() {
        HtmlFormatter formatter = new HtmlFormatter();
        String output = formatter.format(List.of(), "test.yaml");
        assertThat(output).contains("Validation Passed");
    }
}
