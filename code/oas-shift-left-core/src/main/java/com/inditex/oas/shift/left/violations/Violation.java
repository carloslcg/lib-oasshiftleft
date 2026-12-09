package com.inditex.oas.shift.left.violations;

import com.inditex.oas.shift.left.rules.RequirementLevel;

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
 * @param level Severity requirement level ({@code MUST}, {@code SHOULD}, or {@code MAY})
 */
public record Violation(
        String ruleName,
        String ruleDescription,
        String location,
        Integer lineNumber,
        String actualValue,
        String expectedValue,
        String suggestion,
        RequirementLevel level) {

    public Violation {
        level = level != null ? level : RequirementLevel.MUST;
    }

    /** Create violation with line number and default {@link RequirementLevel#MUST} severity. */
    public Violation(
            String ruleName,
            String ruleDescription,
            String location,
            Integer lineNumber,
            String actualValue,
            String expectedValue,
            String suggestion) {
        this(
                ruleName,
                ruleDescription,
                location,
                lineNumber,
                actualValue,
                expectedValue,
                suggestion,
                RequirementLevel.MUST);
    }

    /** Create violation without line number and default {@link RequirementLevel#MUST} severity. */
    public Violation(
            String ruleName,
            String ruleDescription,
            String location,
            String actualValue,
            String expectedValue,
            String suggestion) {
        this(
                ruleName,
                ruleDescription,
                location,
                null,
                actualValue,
                expectedValue,
                suggestion,
                RequirementLevel.MUST);
    }

    /** Returns a copy of this violation tagged with the given {@link RequirementLevel}. */
    public Violation withLevel(RequirementLevel requirementLevel) {
        return new Violation(
                ruleName,
                ruleDescription,
                location,
                lineNumber,
                actualValue,
                expectedValue,
                suggestion,
                requirementLevel);
    }
}
