package com.inditex.oas.shift.left.standards.advanced;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatNoException;
import static org.assertj.core.api.Assertions.catchThrowableOfType;

import com.inditex.oas.shift.left.standards.OasShiftLeft;
import com.inditex.oas.shift.left.violations.OasValidationException;
import org.junit.jupiter.api.Test;

/**
 * Tests for webhook security validation rules.
 *
 * <p>Validates that webhooks (OpenAPI 3.1+) follow security best practices to prevent unauthorized
 * access.
 *
 * @see com.inditex.oas.shift.left.rules.WebhookRules
 * @see com.inditex.oas.shift.left.checkers.WebhookChecker
 */
class WebhookRulesTest {

    // Rule: webhookSecurityValidation

    @Test
    void webhookSecurityValidation_withoutSecurity_shouldReportViolation() {
        var exception =
                catchThrowableOfType(
                        OasValidationException.class,
                        () ->
                                OasShiftLeft.fromResource("/fixtures/webhook-violations.yaml")
                                        .checkWebhook()
                                        .webhookSecurityValidation()
                                        .validate());

        assertThat(exception).isNotNull();
        assertThat(exception.getViolations())
                .isNotEmpty()
                .extracting("ruleName")
                .contains("webhookSecurityValidation");
    }

    @Test
    void webhookSecurityValidation_withSecurity_shouldPass() {
        assertThatNoException()
                .isThrownBy(() ->
                        OasShiftLeft.fromResource("/fixtures/webhook-valid.yaml")
                                .checkWebhook()
                                .webhookSecurityValidation()
                                .validate());
    }

    @Test
    void webhookSecurityValidation_shouldDetectOrderCreatedViolation() {
        var exception =
                catchThrowableOfType(
                        OasValidationException.class,
                        () ->
                                OasShiftLeft.fromResource("/fixtures/webhook-violations.yaml")
                                        .checkWebhook()
                                        .webhookSecurityValidation()
                                        .validate());

        assertThat(exception).isNotNull();
        assertThat(exception.getViolations())
                .anyMatch(v -> v.location().contains("webhooks.orderCreated"));
    }

    @Test
    void webhookSecurityValidation_shouldDetectPaymentProcessedViolation() {
        var exception =
                catchThrowableOfType(
                        OasValidationException.class,
                        () ->
                                OasShiftLeft.fromResource("/fixtures/webhook-violations.yaml")
                                        .checkWebhook()
                                        .webhookSecurityValidation()
                                        .validate());

        assertThat(exception).isNotNull();
        assertThat(exception.getViolations())
                .anyMatch(v -> v.location().contains("webhooks.paymentProcessed"));
    }

    @Test
    void webhookSecurityValidation_shouldDetectMultipleMethodViolations() {
        var exception =
                catchThrowableOfType(
                        OasValidationException.class,
                        () ->
                                OasShiftLeft.fromResource("/fixtures/webhook-violations.yaml")
                                        .checkWebhook()
                                        .webhookSecurityValidation()
                                        .validate());

        assertThat(exception).isNotNull();
        assertThat(exception.getViolations())
                .anyMatch(v -> v.location().contains("webhooks.userUpdated.post"))
                .anyMatch(v -> v.location().contains("webhooks.userUpdated.put"));
    }

    @Test
    void webhookSecurityValidation_shouldAllowOperationLevelSecurity() {
        assertThatNoException()
                .isThrownBy(() ->
                        OasShiftLeft.fromResource("/fixtures/webhook-valid.yaml")
                                .checkWebhook()
                                .webhookSecurityValidation()
                                .validate());
    }

    @Test
    void webhookSecurityValidation_shouldAllowGlobalSecurity() {
        // webhook-valid.yaml has global security that applies to webhooks
        assertThatNoException()
                .isThrownBy(() ->
                        OasShiftLeft.fromResource("/fixtures/webhook-valid.yaml")
                                .checkWebhook()
                                .webhookSecurityValidation()
                                .validate());
    }

    @Test
    void webhookSecurityValidation_shouldAllowOAuth2Security() {
        assertThatNoException()
                .isThrownBy(() ->
                        OasShiftLeft.fromResource("/fixtures/webhook-valid.yaml")
                                .checkWebhook()
                                .webhookSecurityValidation()
                                .validate());
    }

    // Violation Details

    @Test
    void webhookRules_shouldProvideDetailedViolationInfo() {
        var exception =
                catchThrowableOfType(
                        OasValidationException.class,
                        () ->
                                OasShiftLeft.fromResource("/fixtures/webhook-violations.yaml")
                                        .checkWebhook()
                                        .webhookSecurityValidation()
                                        .validate());

        assertThat(exception).isNotNull();
        assertThat(exception.getViolations())
                .isNotEmpty()
                .allSatisfy(violation -> {
                    assertThat(violation.ruleName()).isNotBlank();
                    assertThat(violation.ruleDescription()).isNotBlank();
                    assertThat(violation.location()).startsWith("webhooks.");
                    assertThat(violation.suggestion()).isNotBlank();
                });
    }
}
