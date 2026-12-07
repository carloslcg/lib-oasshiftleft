package org.acme.openapi.violations;

import java.util.List;
import java.util.Map;

/** Exception thrown when OpenAPI spec violates standards. Contains formatted violation report. */
public class OpenApiValidationException extends AssertionError {

    private final List<Violation> violations;

    public OpenApiValidationException(List<Violation> violations) {
        this(violations, Map.of());
    }

    public OpenApiValidationException(
            List<Violation> violations, Map<String, String> justifications) {
        super(ViolationFormatter.format(violations, justifications));
        this.violations = List.copyOf(violations);
    }

    public List<Violation> getViolations() {
        return violations;
    }

    public int getViolationCount() {
        return violations.size();
    }
}
