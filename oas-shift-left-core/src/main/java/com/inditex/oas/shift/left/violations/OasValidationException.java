package com.inditex.oas.shift.left.violations;

import com.inditex.oas.shift.left.standards.ValidationScore;
import java.util.List;
import java.util.Map;

/**
 * Exception thrown when an OpenAPI specification violates standards or fails a grade gate.
 *
 * <p>Extends {@link AssertionError} so JUnit reports contract failures cleanly as assertion
 * failures rather than runtime errors.
 */
public class OasValidationException extends AssertionError {

    private final List<Violation> violations;
    private final ValidationScore score;

    public OasValidationException(List<Violation> violations) {
        this(violations, Map.of(), null, null);
    }

    public OasValidationException(List<Violation> violations, Map<String, String> justifications) {
        this(violations, justifications, null, null);
    }

    public OasValidationException(
            List<Violation> violations,
            Map<String, String> justifications,
            ValidationScore score,
            String specSource) {
        super(ViolationFormatter.format(violations, justifications, score, specSource));
        this.violations = List.copyOf(violations);
        this.score = score;
    }

    public OasValidationException(
            String message, List<Violation> violations, ValidationScore score) {
        super(message);
        this.violations = List.copyOf(violations);
        this.score = score;
    }

    public List<Violation> getViolations() {
        return violations;
    }

    public int getViolationCount() {
        return violations.size();
    }

    /** Returns the computed {@link ValidationScore}, or {@code null} if not calculated. */
    public ValidationScore getScore() {
        return score;
    }
}
