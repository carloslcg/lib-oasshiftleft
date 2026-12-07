package org.acme.openapi.violations;

/**
 * Represents a validation rule violation.
 *
 * @param ruleName Name of the violated rule
 * @param ruleDescription Human-readable rule description
 * @param location JSON path to violation (e.g., "paths./users.get.responses.200")
 * @param lineNumber Optional line number in YAML/JSON source
 * @param actualValue Actual value that violated the rule
 * @param expectedValue Expected value per the standard
 * @param suggestion Actionable suggestion to fix violation
 */
public record Violation(
        String ruleName,
        String ruleDescription,
        String location,
        Integer lineNumber,
        String actualValue,
        String expectedValue,
        String suggestion) {

    /** Create violation without line number. */
    public Violation(
            String ruleName,
            String ruleDescription,
            String location,
            String actualValue,
            String expectedValue,
            String suggestion) {
        this(ruleName, ruleDescription, location, null, actualValue, expectedValue, suggestion);
    }
}
