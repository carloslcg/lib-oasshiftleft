package org.acme.openapi.violations;

import java.util.List;

/** Exception thrown when OpenAPI spec violates standards. Contains formatted violation report. */
public class OpenApiValidationException extends AssertionError {

    private final List<Violation> violations;

    public OpenApiValidationException(List<Violation> violations) {
        super(ViolationFormatter.format(violations));
        this.violations = List.copyOf(violations);
    }

    public List<Violation> getViolations() {
        return violations;
    }

    public int getViolationCount() {
        return violations.size();
    }
}
