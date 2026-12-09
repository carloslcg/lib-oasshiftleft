package com.inditex.oas.shift.left.standards.structural;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowableOfType;

import com.inditex.oas.shift.left.standards.OasShiftLeft;
import com.inditex.oas.shift.left.violations.OasValidationException;
import org.junit.jupiter.api.Test;

/**
 * Tests for schema modeling validation rules.
 *
 * <p>Validates that schemas are properly defined in components/schemas with meaningful names,
 * avoiding inline definitions that harm SDK generation and maintainability.
 *
 * @see com.inditex.oas.shift.left.rules.SchemaRules
 * @see com.inditex.oas.shift.left.checkers.SchemaChecker
 */
class SchemaDefinitionRulesTest {

    // Rule: noInlineSchemas

    @Test
    void noInlineSchemas_withInlineRequestBodySchema_shouldReportViolation() {
        var exception =
                catchThrowableOfType(
                        OasValidationException.class,
                        () ->
                                OasShiftLeft.fromResource("/fixtures/schema-violations.yaml")
                                        .checkSchema()
                                        .noInlineSchemas()
                                        .validate());

        assertThat(exception).isNotNull();
        assertThat(exception.getViolations())
                .isNotEmpty()
                .extracting("ruleName")
                .contains("noInlineSchemas");
    }

    @Test
    void noInlineSchemas_withInlineResponseSchema_shouldReportViolation() {
        var exception =
                catchThrowableOfType(
                        OasValidationException.class,
                        () ->
                                OasShiftLeft.fromResource("/fixtures/schema-violations.yaml")
                                        .checkSchema()
                                        .noInlineSchemas()
                                        .validate());

        assertThat(exception).isNotNull();
        assertThat(exception.getViolations()).hasSizeGreaterThanOrEqualTo(2);
    }

    @Test
    void noInlineSchemas_withReferencedSchemas_shouldPass() {
        OasShiftLeft.fromResource("/fixtures/valid-api.yaml")
                .checkSchema()
                .noInlineSchemas()
                .validate();
    }

    // Rule: allSchemasNamed

    @Test
    void allSchemasNamed_withGenericNames_shouldReportViolation() {
        var exception =
                catchThrowableOfType(
                        OasValidationException.class,
                        () ->
                                OasShiftLeft.fromResource("/fixtures/schema-violations.yaml")
                                        .checkSchema()
                                        .allSchemasNamed()
                                        .validate());

        assertThat(exception).isNotNull();
        assertThat(exception.getViolations())
                .isNotEmpty()
                .extracting("ruleName")
                .contains("allSchemasNamed");
    }

    @Test
    void allSchemasNamed_withDescriptiveNames_shouldPass() {
        // Well-named schemas should pass
        OasShiftLeft.fromResource("/fixtures/http-method-violations.yaml")
                .checkSchema()
                .allSchemasNamed()
                .validate();

        // No exception thrown = test passes
    }

    @Test
    void allSchemasNamed_withDomainSpecificNames_shouldPass() {
        // Domain-specific schema names should pass
        OasShiftLeft.fromResource("/fixtures/documentation-violations.yaml")
                .checkSchema()
                .allSchemasNamed()
                .validate();

        // No exception thrown = test passes
    }
}
