package inditex.oasleft.violations;

import java.util.List;
import java.util.Map;

/** Exception thrown when OpenAPI spec violates standards. Contains formatted violation report. */
public class OasValidationException extends AssertionError {

    private final List<Violation> violations;

    public OasValidationException(List<Violation> violations) {
        this(violations, Map.of());
    }

    public OasValidationException(List<Violation> violations, Map<String, String> justifications) {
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
