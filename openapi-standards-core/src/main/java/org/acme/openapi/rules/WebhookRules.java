package org.acme.openapi.rules;

import io.swagger.v3.oas.models.OpenAPI;
import java.util.ArrayList;
import java.util.List;
import org.acme.openapi.violations.Violation;

/**
 * Validation rules for webhook security and configuration.
 *
 * <p>Webhooks (OpenAPI 3.1+) are reverse APIs where the server makes HTTP requests to client
 * endpoints. Proper security validation ensures webhooks are protected against unauthorized access
 * and data tampering.
 *
 * @see <a href="https://spec.openapis.org/oas/v3.1.0#webhook-object">OpenAPI 3.1 Webhooks</a>
 */
public final class WebhookRules {

    private WebhookRules() {}

    /**
     * Validates that all webhook endpoints require authentication.
     *
     * <p><strong>Requirement Level</strong>: MUST (Security critical)
     *
     * <p><strong>Rationale</strong>: Webhooks without authentication allow unauthorized parties to
     * trigger actions or receive sensitive data. All webhook endpoints MUST require security
     * schemes (OAuth2, API Key, etc.) to prevent unauthorized access.
     *
     * <p><strong>Best Practices</strong>:
     *
     * <ul>
     *   <li>Use OAuth 2.0 or API Key authentication
     *   <li>Implement signature verification (HMAC)
     *   <li>Support IP whitelisting for additional security
     * </ul>
     *
     * <p><strong>Violation Example</strong>:
     *
     * <pre>{@code
     * webhooks:
     *   orderCreated:
     *     post:
     *       # Missing security requirement - VIOLATION
     *       requestBody: ...
     * }</pre>
     *
     * <p><strong>Compliant Example</strong>:
     *
     * <pre>{@code
     * webhooks:
     *   orderCreated:
     *     post:
     *       security:
     *         - apiKey: []
     *       requestBody: ...
     * }</pre>
     *
     * @see <a href="https://www.speakeasy.com/openapi/webhooks">Speakeasy Webhook Best
     *     Practices</a>
     */
    public static final class WebhookSecurityValidationRule implements ValidationRule {

        @Override
        public List<Violation> validate(OpenAPI spec) {
            var violations = new ArrayList<Violation>();

            // OpenAPI 3.1+ webhooks
            var webhooks = spec.getWebhooks();
            if (webhooks == null || webhooks.isEmpty()) {
                return violations; // No webhooks defined, rule doesn't apply
            }

            for (var entry : webhooks.entrySet()) {
                var webhookName = entry.getKey();
                var pathItem = entry.getValue();

                if (pathItem == null) {
                    continue;
                }

                // Check all HTTP methods in the webhook
                pathItem.readOperationsMap()
                        .forEach(
                                (method, operation) -> {
                                    if (operation == null) {
                                        return;
                                    }

                                    // Check if operation has security requirement
                                    var security = operation.getSecurity();
                                    var hasGlobalSecurity =
                                            spec.getSecurity() != null
                                                    && !spec.getSecurity().isEmpty();

                                    if ((security == null || security.isEmpty())
                                            && !hasGlobalSecurity) {
                                        violations.add(
                                                new Violation(
                                                        name(),
                                                        description(),
                                                        "webhooks."
                                                                + webhookName
                                                                + "."
                                                                + method.name().toLowerCase(),
                                                        "No security requirement defined",
                                                        "security: [apiKey: []] or security: [oauth2: [scope]]",
                                                        "Add security requirement (e.g., apiKey, oauth2) to webhook operation. "
                                                                + "Consider implementing HMAC signature verification for additional security."));
                                    }
                                });
            }

            return violations;
        }

        @Override
        public String name() {
            return "webhookSecurityValidation";
        }

        @Override
        public String description() {
            return "All webhook endpoints MUST require authentication to prevent unauthorized access";
        }

        @Override
        public RequirementLevel level() {
            return RequirementLevel.MUST;
        }
    }
}
