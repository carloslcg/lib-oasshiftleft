package org.acme.openapi.standards.operational;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatNoException;
import static org.assertj.core.api.Assertions.catchThrowableOfType;

import org.acme.openapi.standards.OpenApiStandards;
import org.acme.openapi.violations.OpenApiValidationException;
import org.junit.jupiter.api.Test;

/**
 * Tests for HTTP caching standards validation rules.
 *
 * <p>Validates that APIs follow HTTP caching best practices: Cache-Control headers, prevention of
 * caching for mutations, conditional request support, and optimistic locking.
 *
 * @see org.acme.openapi.rules.CachingRules
 * @see org.acme.openapi.checkers.CachingChecker
 */
class CachingRulesTest {

    // Rule: getOperationsSpecifyCacheability

    @Test
    void getOperationsSpecifyCacheability_withoutCacheControl_shouldReportViolation() {
        var exception =
                catchThrowableOfType(
                        () ->
                                OpenApiStandards.fromResource("/fixtures/caching-violations.yaml")
                                        .checkCaching()
                                        .getOperationsSpecifyCacheability()
                                        .validate(),
                        OpenApiValidationException.class);

        assertThat(exception).isNotNull();
        assertThat(exception.getViolations())
                .isNotEmpty()
                .extracting("ruleName")
                .contains("getOperationsSpecifyCacheability");
    }

    @Test
    void getOperationsSpecifyCacheability_withCacheControl_shouldPass() {
        assertThatNoException()
                .isThrownBy(
                        () ->
                                OpenApiStandards.fromResource("/fixtures/caching-valid.yaml")
                                        .checkCaching()
                                        .getOperationsSpecifyCacheability()
                                        .validate());
    }

    // Rule: mutableOperationsPreventCaching

    @Test
    void mutableOperationsPreventCaching_postWithoutCacheControl_shouldReportViolation() {
        var exception =
                catchThrowableOfType(
                        () ->
                                OpenApiStandards.fromResource("/fixtures/caching-violations.yaml")
                                        .checkCaching()
                                        .mutableOperationsPreventCaching()
                                        .validate(),
                        OpenApiValidationException.class);

        assertThat(exception).isNotNull();
        assertThat(exception.getViolations())
                .isNotEmpty()
                .anyMatch(v -> v.location().contains("post"));
    }

    @Test
    void mutableOperationsPreventCaching_putWithoutCacheControl_shouldReportViolation() {
        var exception =
                catchThrowableOfType(
                        () ->
                                OpenApiStandards.fromResource("/fixtures/caching-violations.yaml")
                                        .checkCaching()
                                        .mutableOperationsPreventCaching()
                                        .validate(),
                        OpenApiValidationException.class);

        assertThat(exception).isNotNull();
        assertThat(exception.getViolations()).anyMatch(v -> v.location().contains("put"));
    }

    @Test
    void mutableOperationsPreventCaching_patchWithoutCacheControl_shouldReportViolation() {
        var exception =
                catchThrowableOfType(
                        () ->
                                OpenApiStandards.fromResource("/fixtures/caching-violations.yaml")
                                        .checkCaching()
                                        .mutableOperationsPreventCaching()
                                        .validate(),
                        OpenApiValidationException.class);

        assertThat(exception).isNotNull();
        assertThat(exception.getViolations()).anyMatch(v -> v.location().contains("patch"));
    }

    @Test
    void mutableOperationsPreventCaching_deleteWithoutCacheControl_shouldReportViolation() {
        var exception =
                catchThrowableOfType(
                        () ->
                                OpenApiStandards.fromResource("/fixtures/caching-violations.yaml")
                                        .checkCaching()
                                        .mutableOperationsPreventCaching()
                                        .validate(),
                        OpenApiValidationException.class);

        assertThat(exception).isNotNull();
        assertThat(exception.getViolations()).anyMatch(v -> v.location().contains("delete"));
    }

    @Test
    void mutableOperationsPreventCaching_withProperCacheControl_shouldPass() {
        assertThatNoException()
                .isThrownBy(
                        () ->
                                OpenApiStandards.fromResource("/fixtures/caching-valid.yaml")
                                        .checkCaching()
                                        .mutableOperationsPreventCaching()
                                        .validate());
    }

    // Rule: conditionalRequestSupport

    @Test
    void conditionalRequestSupport_withoutETagOrLastModified_shouldReportViolation() {
        var exception =
                catchThrowableOfType(
                        () ->
                                OpenApiStandards.fromResource("/fixtures/caching-violations.yaml")
                                        .checkCaching()
                                        .conditionalRequestSupport()
                                        .validate(),
                        OpenApiValidationException.class);

        assertThat(exception).isNotNull();
        assertThat(exception.getViolations())
                .isNotEmpty()
                .extracting("ruleName")
                .contains("conditionalRequestSupport");
    }

    @Test
    void conditionalRequestSupport_withETagButNo304Response_shouldReportViolation() {
        var exception =
                catchThrowableOfType(
                        () ->
                                OpenApiStandards.fromResource("/fixtures/caching-violations.yaml")
                                        .checkCaching()
                                        .conditionalRequestSupport()
                                        .validate(),
                        OpenApiValidationException.class);

        assertThat(exception).isNotNull();
        assertThat(exception.getViolations())
                .anyMatch(v -> v.location().contains("/v1/orders/{orderId}"));
    }

    @Test
    void conditionalRequestSupport_withETagAnd304Response_shouldPass() {
        assertThatNoException()
                .isThrownBy(
                        () ->
                                OpenApiStandards.fromResource("/fixtures/caching-valid.yaml")
                                        .checkCaching()
                                        .conditionalRequestSupport()
                                        .validate());
    }

    @Test
    void conditionalRequestSupport_withLastModifiedAnd304Response_shouldPass() {
        // Valid fixture has Last-Modified with 304, should pass
        assertThatNoException()
                .isThrownBy(
                        () ->
                                OpenApiStandards.fromResource("/fixtures/caching-valid.yaml")
                                        .checkCaching()
                                        .conditionalRequestSupport()
                                        .validate());
    }

    // Rule: optimisticLockingSupport

    @Test
    void optimisticLockingSupport_putWithoutIfMatch_shouldReportViolation() {
        var exception =
                catchThrowableOfType(
                        () ->
                                OpenApiStandards.fromResource("/fixtures/caching-violations.yaml")
                                        .checkCaching()
                                        .optimisticLockingSupport()
                                        .validate(),
                        OpenApiValidationException.class);

        assertThat(exception).isNotNull();
        assertThat(exception.getViolations()).anyMatch(v -> v.location().contains("put"));
    }

    @Test
    void optimisticLockingSupport_patchWithoutIfMatch_shouldReportViolation() {
        var exception =
                catchThrowableOfType(
                        () ->
                                OpenApiStandards.fromResource("/fixtures/caching-violations.yaml")
                                        .checkCaching()
                                        .optimisticLockingSupport()
                                        .validate(),
                        OpenApiValidationException.class);

        assertThat(exception).isNotNull();
        assertThat(exception.getViolations())
                .anyMatch(
                        v ->
                                v.location().contains("patch")
                                        && v.location().contains("/v1/products/{productId}"));
    }

    @Test
    void optimisticLockingSupport_withIfMatchButNo412Response_shouldReportViolation() {
        var exception =
                catchThrowableOfType(
                        () ->
                                OpenApiStandards.fromResource("/fixtures/caching-violations.yaml")
                                        .checkCaching()
                                        .optimisticLockingSupport()
                                        .validate(),
                        OpenApiValidationException.class);

        assertThat(exception).isNotNull();
        assertThat(exception.getViolations())
                .anyMatch(
                        v ->
                                v.location().contains("/v1/orders/{orderId}.patch")
                                        && v.actualValue().contains("412"));
    }

    @Test
    void optimisticLockingSupport_withIfMatchAnd412Response_shouldPass() {
        assertThatNoException()
                .isThrownBy(
                        () ->
                                OpenApiStandards.fromResource("/fixtures/caching-valid.yaml")
                                        .checkCaching()
                                        .optimisticLockingSupport()
                                        .validate());
    }

    // Integration Tests

    @Test
    void allCachingRules_onViolations_shouldDetectAll() {
        var exception =
                catchThrowableOfType(
                        () ->
                                OpenApiStandards.fromResource("/fixtures/caching-violations.yaml")
                                        .checkCaching()
                                        .getOperationsSpecifyCacheability()
                                        .checkCaching()
                                        .mutableOperationsPreventCaching()
                                        .checkCaching()
                                        .conditionalRequestSupport()
                                        .checkCaching()
                                        .optimisticLockingSupport()
                                        .validate(),
                        OpenApiValidationException.class);

        assertThat(exception).isNotNull();
        assertThat(exception.getViolations()).hasSizeGreaterThanOrEqualTo(4);

        var ruleNames = exception.getViolations().stream().map(v -> v.ruleName()).toList();
        assertThat(ruleNames).contains("getOperationsSpecifyCacheability");
        assertThat(ruleNames).contains("mutableOperationsPreventCaching");
        assertThat(ruleNames).contains("conditionalRequestSupport");
        assertThat(ruleNames).contains("optimisticLockingSupport");
    }

    @Test
    void allCachingRules_onValidSpec_shouldPass() {
        assertThatNoException()
                .isThrownBy(
                        () ->
                                OpenApiStandards.fromResource("/fixtures/caching-valid.yaml")
                                        .checkCaching()
                                        .getOperationsSpecifyCacheability()
                                        .checkCaching()
                                        .mutableOperationsPreventCaching()
                                        .checkCaching()
                                        .conditionalRequestSupport()
                                        .checkCaching()
                                        .optimisticLockingSupport()
                                        .validate());
    }

    // Violation Details

    @Test
    void cachingRules_shouldProvideDetailedViolationInfo() {
        var exception =
                catchThrowableOfType(
                        () ->
                                OpenApiStandards.fromResource("/fixtures/caching-violations.yaml")
                                        .checkCaching()
                                        .getOperationsSpecifyCacheability()
                                        .validate(),
                        OpenApiValidationException.class);

        assertThat(exception).isNotNull();
        assertThat(exception.getViolations())
                .isNotEmpty()
                .allSatisfy(
                        violation -> {
                            assertThat(violation.ruleName()).isNotBlank();
                            assertThat(violation.ruleDescription()).isNotBlank();
                            assertThat(violation.location()).startsWith("paths.");
                            assertThat(violation.suggestion()).isNotBlank();
                        });
    }
}
