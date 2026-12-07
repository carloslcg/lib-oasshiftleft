package org.acme.openapi.engine;

import java.util.List;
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

    private static boolean isExcepted(Violation violation, ValidationContext context) {
        // Find rule that generated this violation
        return context.getRules().stream()
                .filter(rule -> rule.name().equals(violation.ruleName()))
                .anyMatch(rule -> context.isExcepted(rule, violation.location()));
    }
}
