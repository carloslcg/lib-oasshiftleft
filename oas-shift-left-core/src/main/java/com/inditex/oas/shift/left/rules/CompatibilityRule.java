package com.inditex.oas.shift.left.rules;

import com.inditex.oas.shift.left.violations.Violation;
import io.swagger.v3.oas.models.OpenAPI;
import java.util.List;

/**
 * Interface for rules that validate compatibility between two versions of an OpenAPI specification.
 *
 * <p>Compatibility rules identify breaking changes that could affect existing API consumers.
 */
public interface CompatibilityRule {

    /**
     * Validates compatibility between old and new versions of the specification.
     *
     * @param oldSpec The previous version of the specification
     * @param newSpec The new version of the specification
     * @return List of compatibility violations (breaking changes)
     */
    List<Violation> validate(OpenAPI oldSpec, OpenAPI newSpec);

    /**
     * Unique name of the compatibility rule.
     *
     * @return rule name
     */
    String name();

    /**
     * Human-readable description of the compatibility rule.
     *
     * @return rule description
     */
    default String description() {
        return "";
    }
}
