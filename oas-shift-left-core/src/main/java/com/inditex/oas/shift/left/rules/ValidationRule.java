package com.inditex.oas.shift.left.rules;

import com.inditex.oas.shift.left.violations.Violation;
import io.swagger.v3.oas.models.OpenAPI;
import java.util.List;

/** Represents a validation rule that can be applied to an OpenAPI specification. */
@FunctionalInterface
public interface ValidationRule {

    /**
     * Validate the OpenAPI specification.
     *
     * @param spec OpenAPI specification to validate
     * @return List of violations (empty if validation passes)
     */
    List<Violation> validate(OpenAPI spec);

    /**
     * Rule name for reporting. Default implementation uses class simple name.
     *
     * @return Rule name
     */
    default String name() {
        return getClass().getSimpleName();
    }

    /**
     * Human-readable rule description.
     *
     * @return Rule description
     */
    default String description() {
        return "Validates OpenAPI specification against standard";
    }

    /**
     * Requirement level (MUST, SHOULD, MAY) per RFC 2119.
     *
     * @return Requirement level
     */
    default RequirementLevel level() {
        return RequirementLevel.MUST;
    }
}
