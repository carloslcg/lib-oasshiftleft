package org.acme.openapi.standards.advanced;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.acme.openapi.standards.OpenApiStandards;
import org.acme.openapi.violations.OpenApiValidationException;
import org.junit.jupiter.api.Test;

/** Tests for idempotency validation rules. */
class IdempotencyRulesTest {

    private static final String BASE_PATH = "src/test/resources/advanced/idempotency/";

    @Test
    void shouldPassWhenMutationOperationsIncludeIdempotencyKey() {
        // Valid: POST has Idempotency-Key header
        OpenApiStandards.from(BASE_PATH + "valid-with-idempotency-key.yaml")
                .checkIdempotency()
                .mutationOperationsIncludeIdempotencyKey()
                .validate();
    }

    @Test
    void shouldFailWhenMutationOperationsMissingIdempotencyKey() {
        assertThatThrownBy(
                        () ->
                                OpenApiStandards.from(BASE_PATH + "missing-idempotency-key.yaml")
                                        .checkIdempotency()
                                        .mutationOperationsIncludeIdempotencyKey()
                                        .validate())
                .isInstanceOf(OpenApiValidationException.class)
                .hasMessageContaining("mutationOperationsIncludeIdempotencyKey")
                .hasMessageContaining("missing idempotency key support");
    }

    @Test
    void shouldPassWhenIdempotentOperationsAreDocumented() {
        // Valid: GET/PUT/DELETE have idempotency documentation
        OpenApiStandards.from(BASE_PATH + "valid-idempotent-documented.yaml")
                .checkIdempotency()
                .idempotentOperationsDocumented()
                .validate();
    }

    @Test
    void shouldFailWhenIdempotentOperationsMissingDocumentation() {
        assertThatThrownBy(
                        () ->
                                OpenApiStandards.from(
                                                BASE_PATH
                                                        + "missing-idempotency-documentation.yaml")
                                        .checkIdempotency()
                                        .idempotentOperationsDocumented()
                                        .validate())
                .isInstanceOf(OpenApiValidationException.class)
                .hasMessageContaining("idempotentOperationsDocumented")
                .hasMessageContaining("missing idempotency documentation");
    }

    @Test
    void shouldPassWhenPostCreationSupportsIdempotency() {
        // Valid: POST has Idempotency-Key header and 409 response
        OpenApiStandards.from(BASE_PATH + "valid-post-with-idempotency.yaml")
                .checkIdempotency()
                .postCreationSupportsIdempotency()
                .validate();
    }

    @Test
    void shouldFailWhenPostCreationMissingIdempotencySupport() {
        assertThatThrownBy(
                        () ->
                                OpenApiStandards.from(
                                                BASE_PATH + "post-missing-idempotency-support.yaml")
                                        .checkIdempotency()
                                        .postCreationSupportsIdempotency()
                                        .validate())
                .isInstanceOf(OpenApiValidationException.class)
                .hasMessageContaining("postCreationSupportsIdempotency")
                .hasMessageContaining("missing complete idempotency support");
    }

    @Test
    void shouldPassAllIdempotencyRulesTogether() {
        // Valid: Complete idempotency implementation
        var standards = OpenApiStandards.from(BASE_PATH + "complete-idempotency.yaml");

        standards.checkIdempotency().mutationOperationsIncludeIdempotencyKey().validate();
        standards.checkIdempotency().idempotentOperationsDocumented().validate();
        standards.checkIdempotency().postCreationSupportsIdempotency().validate();
    }

    @Test
    void shouldProvideDetailedViolationInformation() {
        try {
            OpenApiStandards.from(BASE_PATH + "missing-idempotency-key.yaml")
                    .checkIdempotency()
                    .mutationOperationsIncludeIdempotencyKey()
                    .validate();
        } catch (OpenApiValidationException e) {
            var violations = e.getViolations();
            assertThat(violations).isNotEmpty();

            var violation = violations.get(0);
            assertThat(violation.ruleName()).isEqualTo("mutationOperationsIncludeIdempotencyKey");
            assertThat(violation.ruleDescription())
                    .contains("SHOULD support idempotency keys to prevent duplicate operations");
            assertThat(violation.location()).contains("paths");
            assertThat(violation.actualValue()).contains("missing idempotency key support");
            assertThat(violation.expectedValue()).contains("Idempotency-Key");
            assertThat(violation.suggestion()).contains("Add Idempotency-Key header parameter");
        }
    }

    @Test
    void shouldAcceptStandardIdempotencyKeyHeader() {
        // Valid: Using standard Idempotency-Key header
        OpenApiStandards.from(BASE_PATH + "standard-idempotency-key.yaml")
                .checkIdempotency()
                .mutationOperationsIncludeIdempotencyKey()
                .validate();
    }

    @Test
    void shouldAcceptXIdempotencyKeyHeader() {
        // Valid: Using X-Idempotency-Key header (alternative)
        OpenApiStandards.from(BASE_PATH + "x-idempotency-key.yaml")
                .checkIdempotency()
                .mutationOperationsIncludeIdempotencyKey()
                .validate();
    }
}
