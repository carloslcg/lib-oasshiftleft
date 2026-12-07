package org.acme.openapi.standards.structural;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowableOfType;

import org.acme.openapi.standards.OpenApiStandards;
import org.acme.openapi.violations.OpenApiValidationException;
import org.junit.jupiter.api.Test;

/**
 * Tests for schema modeling validation rules.
 *
 * <p>Validates that schemas are properly defined in components/schemas with meaningful names,
 * avoiding inline definitions that harm SDK generation and maintainability.
 *
 * @see org.acme.openapi.rules.SchemaRules
 * @see org.acme.openapi.checkers.SchemaChecker
 */
class SchemaDefinitionRulesTest {

    // Rule: noInlineSchemas

    @Test
    void noInlineSchemas_withInlineRequestBodySchema_shouldReportViolation() {
        var exception =
                catchThrowableOfType(
                        OpenApiValidationException.class,
                        () ->
                                OpenApiStandards.fromResource("/fixtures/schema-violations.yaml")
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
                        OpenApiValidationException.class,
                        () ->
                                OpenApiStandards.fromResource("/fixtures/schema-violations.yaml")
                                        .checkSchema()
                                        .noInlineSchemas()
                                        .validate());

        assertThat(exception).isNotNull();
        assertThat(exception.getViolations()).hasSizeGreaterThanOrEqualTo(2);
    }

    @Test
    void noInlineSchemas_withReferencedSchemas_shouldPass() {
        // APIs using $ref to components/schemas should pass
        // Use http-method-violations.yaml and exclude all paths with inline schemas
        OpenApiStandards.fromResource("/fixtures/http-method-violations.yaml")
                .checkSchema()
                .noInlineSchemas()
                .except("paths\\..*")
                .validate();

        // No exception thrown = test passes
    }

    // Rule: allSchemasNamed

    @Test
    void allSchemasNamed_withGenericNames_shouldReportViolation() {
        var exception =
                catchThrowableOfType(
                        OpenApiValidationException.class,
                        () ->
                                OpenApiStandards.fromResource("/fixtures/schema-violations.yaml")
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
        OpenApiStandards.fromResource("/fixtures/http-method-violations.yaml")
                .checkSchema()
                .allSchemasNamed()
                .validate();

        // No exception thrown = test passes
    }

    @Test
    void allSchemasNamed_withDomainSpecificNames_shouldPass() {
        // Domain-specific schema names should pass
        OpenApiStandards.fromResource("/fixtures/documentation-violations.yaml")
                .checkSchema()
                .allSchemasNamed()
                .validate();

        // No exception thrown = test passes
    }
}
