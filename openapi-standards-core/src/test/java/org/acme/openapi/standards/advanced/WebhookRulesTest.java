package org.acme.openapi.standards.advanced;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatNoException;
import static org.assertj.core.api.Assertions.catchThrowableOfType;

import org.acme.openapi.standards.OpenApiStandards;
import org.acme.openapi.violations.OpenApiValidationException;
import org.junit.jupiter.api.Test;

/**
 * Tests for webhook security validation rules.
 *
 * <p>Validates that webhooks (OpenAPI 3.1+) follow security best practices to prevent unauthorized
 * access.
 *
 * @see org.acme.openapi.rules.WebhookRules
 * @see org.acme.openapi.checkers.WebhookChecker
 */
class WebhookRulesTest {

    // Rule: webhookSecurityValidation

    @Test
    void webhookSecurityValidation_withoutSecurity_shouldReportViolation() {
        var exception =
                catchThrowableOfType(
                        () ->
                                OpenApiStandards.fromResource("/fixtures/webhook-violations.yaml")
                                        .checkWebhook()
                                        .webhookSecurityValidation()
                                        .validate(),
                        OpenApiValidationException.class);

        assertThat(exception).isNotNull();
        assertThat(exception.getViolations())
                .isNotEmpty()
                .extracting("ruleName")
                .contains("webhookSecurityValidation");
    }

    @Test
    void webhookSecurityValidation_withSecurity_shouldPass() {
        assertThatNoException()
                .isThrownBy(
                        () ->
                                OpenApiStandards.fromResource("/fixtures/webhook-valid.yaml")
                                        .checkWebhook()
                                        .webhookSecurityValidation()
                                        .validate());
    }

    @Test
    void webhookSecurityValidation_shouldDetectOrderCreatedViolation() {
        var exception =
                catchThrowableOfType(
                        () ->
                                OpenApiStandards.fromResource("/fixtures/webhook-violations.yaml")
                                        .checkWebhook()
                                        .webhookSecurityValidation()
                                        .validate(),
                        OpenApiValidationException.class);

        assertThat(exception).isNotNull();
        assertThat(exception.getViolations())
                .anyMatch(v -> v.location().contains("webhooks.orderCreated"));
    }

    @Test
    void webhookSecurityValidation_shouldDetectPaymentProcessedViolation() {
        var exception =
                catchThrowableOfType(
                        () ->
                                OpenApiStandards.fromResource("/fixtures/webhook-violations.yaml")
                                        .checkWebhook()
                                        .webhookSecurityValidation()
                                        .validate(),
                        OpenApiValidationException.class);

        assertThat(exception).isNotNull();
        assertThat(exception.getViolations())
                .anyMatch(v -> v.location().contains("webhooks.paymentProcessed"));
    }

    @Test
    void webhookSecurityValidation_shouldDetectMultipleMethodViolations() {
        var exception =
                catchThrowableOfType(
                        () ->
                                OpenApiStandards.fromResource("/fixtures/webhook-violations.yaml")
                                        .checkWebhook()
                                        .webhookSecurityValidation()
                                        .validate(),
                        OpenApiValidationException.class);

        assertThat(exception).isNotNull();
        assertThat(exception.getViolations())
                .anyMatch(v -> v.location().contains("webhooks.userUpdated.post"))
                .anyMatch(v -> v.location().contains("webhooks.userUpdated.put"));
    }

    @Test
    void webhookSecurityValidation_shouldAllowOperationLevelSecurity() {
        assertThatNoException()
                .isThrownBy(
                        () ->
                                OpenApiStandards.fromResource("/fixtures/webhook-valid.yaml")
                                        .checkWebhook()
                                        .webhookSecurityValidation()
                                        .validate());
    }

    @Test
    void webhookSecurityValidation_shouldAllowGlobalSecurity() {
        // webhook-valid.yaml has global security that applies to webhooks
        assertThatNoException()
                .isThrownBy(
                        () ->
                                OpenApiStandards.fromResource("/fixtures/webhook-valid.yaml")
                                        .checkWebhook()
                                        .webhookSecurityValidation()
                                        .validate());
    }

    @Test
    void webhookSecurityValidation_shouldAllowOAuth2Security() {
        assertThatNoException()
                .isThrownBy(
                        () ->
                                OpenApiStandards.fromResource("/fixtures/webhook-valid.yaml")
                                        .checkWebhook()
                                        .webhookSecurityValidation()
                                        .validate());
    }

    // Violation Details

    @Test
    void webhookRules_shouldProvideDetailedViolationInfo() {
        var exception =
                catchThrowableOfType(
                        () ->
                                OpenApiStandards.fromResource("/fixtures/webhook-violations.yaml")
                                        .checkWebhook()
                                        .webhookSecurityValidation()
                                        .validate(),
                        OpenApiValidationException.class);

        assertThat(exception).isNotNull();
        assertThat(exception.getViolations())
                .isNotEmpty()
                .allSatisfy(
                        violation -> {
                            assertThat(violation.ruleName()).isNotBlank();
                            assertThat(violation.ruleDescription()).isNotBlank();
                            assertThat(violation.location()).startsWith("webhooks.");
                            assertThat(violation.suggestion()).isNotBlank();
                        });
    }
}
