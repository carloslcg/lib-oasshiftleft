package org.acme.openapi.engine;

import java.util.List;
import org.acme.openapi.rules.RequirementLevel;
import org.acme.openapi.standards.ValidationContext;
import org.acme.openapi.violations.Violation;

/** Executes validation rules against an OpenAPI specification. */
public final class RuleExecutor {

    private RuleExecutor() {}

    /**
     * Execute all registered validation rules in parallel.
     *
     * @param context Validation context with spec and rules
     * @return List of violations (empty if all checks pass)
     */
    public static List<Violation> execute(ValidationContext context) {
        return context.getRules().parallelStream()
                .flatMap(rule -> rule.validate(context.getSpec()).stream())
                .filter(violation -> !isExcepted(violation, context))
                .toList();
    }

    /**
     * Execute only registered rules matching the given {@link RequirementLevel}.
     *
     * @param context Validation context with spec and rules
     * @param level Requirement level to filter by (MUST, SHOULD, MAY)
     * @return List of violations for rules at that level
     */
    public static List<Violation> execute(ValidationContext context, RequirementLevel level) {
        return context.getRules().parallelStream()
                .filter(rule -> rule.level() == level)
                .flatMap(rule -> rule.validate(context.getSpec()).stream())
                .filter(violation -> !isExcepted(violation, context))
                .toList();
    }

    private static boolean isExcepted(Violation violation, ValidationContext context) {
        // Find rule that generated this violation
        return context.getRules().stream()
                .filter(rule -> rule.name().equals(violation.ruleName()))
                .anyMatch(rule -> context.isExcepted(rule, violation.location()));
    }
}
