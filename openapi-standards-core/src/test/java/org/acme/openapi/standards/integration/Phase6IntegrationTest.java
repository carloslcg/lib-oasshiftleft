package org.acme.openapi.standards.integration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.acme.openapi.standards.OpenApiStandards;
import org.acme.openapi.violations.OpenApiValidationException;
import org.junit.jupiter.api.Test;

/**
 * Integration tests for Phase 6 advanced rules working together. Tests realistic API scenarios
 * combining HATEOAS, idempotency, and bulk operations.
 */
class Phase6IntegrationTest {

    private static final String BASE_PATH = "src/test/resources/integration/phase6/";

    @Test
    void shouldPassCompleteAdvancedRestApi() {
        // Valid: API with all Phase 6 advanced features
        var standards = OpenApiStandards.from(BASE_PATH + "complete-advanced-api.yaml");

        // Validate all HATEOAS rules
        standards.checkHateoas().includesLinkRelations().validate();
        standards.checkHateoas().linksFollowRFC8288().validate();
        standards.checkHateoas().paginationIncludesLinkRelations().validate();

        // Validate all idempotency rules
        standards.checkIdempotency().mutationOperationsIncludeIdempotencyKey().validate();
        standards.checkIdempotency().idempotentOperationsDocumented().validate();
        standards.checkIdempotency().postCreationSupportsIdempotency().validate();

        // Validate all bulk operations rules
        standards.checkBulkOperations().bulkOperationsSupported().validate();
        standards.checkBulkOperations().bulkRequestsHaveLimits().validate();
        standards.checkBulkOperations().bulkResponsesIncludeItemResults().validate();
        standards.checkBulkOperations().bulkOperationsSupportPartialSuccess().validate();
    }

    @Test
    void shouldFailApiMissingMultipleAdvancedFeatures() {
        var spec = BASE_PATH + "missing-advanced-features.yaml";

        // Each rule should fail independently
        assertThatThrownBy(
                        () ->
                                OpenApiStandards.from(spec)
                                        .checkHateoas()
                                        .includesLinkRelations()
                                        .validate())
                .isInstanceOf(OpenApiValidationException.class);

        assertThatThrownBy(
                        () ->
                                OpenApiStandards.from(spec)
                                        .checkIdempotency()
                                        .mutationOperationsIncludeIdempotencyKey()
                                        .validate())
                .isInstanceOf(OpenApiValidationException.class);

        assertThatThrownBy(
                        () ->
                                OpenApiStandards.from(spec)
                                        .checkBulkOperations()
                                        .bulkOperationsSupported()
                                        .validate())
                .isInstanceOf(OpenApiValidationException.class);
    }

    @Test
    void shouldValidateAdvancedEcommerceApi() {
        // Realistic e-commerce API with orders, payments, and inventory
        var standards = OpenApiStandards.from(BASE_PATH + "ecommerce-api.yaml");

        // Orders should support bulk creation with idempotency
        standards.checkBulkOperations().bulkOperationsSupported().validate();
        standards.checkIdempotency().postCreationSupportsIdempotency().validate();

        // Order responses should include HATEOAS links
        standards.checkHateoas().includesLinkRelations().validate();

        // Collection endpoints should have pagination links
        standards.checkHateoas().paginationIncludesLinkRelations().validate();
    }

    @Test
    void shouldValidateAdvancedSaasApi() {
        // SaaS API with subscriptions, webhooks, and batch operations
        var standards = OpenApiStandards.from(BASE_PATH + "saas-api.yaml");

        // Subscription operations should be idempotent
        standards.checkIdempotency().idempotentOperationsDocumented().validate();

        // Batch operations for user provisioning
        standards.checkBulkOperations().bulkRequestsHaveLimits().validate();
        standards.checkBulkOperations().bulkOperationsSupportPartialSuccess().validate();

        // Resource responses with HATEOAS
        standards.checkHateoas().linksFollowRFC8288().validate();
    }

    @Test
    void shouldProvideDetailedViolationsForMultipleRules() {
        var spec = BASE_PATH + "missing-advanced-features.yaml";

        // Test HATEOAS violations
        try {
            OpenApiStandards.from(spec).checkHateoas().includesLinkRelations().validate();
        } catch (OpenApiValidationException e) {
            assertThat(e.getViolations()).isNotEmpty();
            assertThat(e.getViolations().get(0).ruleName()).isEqualTo("includesLinkRelations");
        }

        // Test Idempotency violations
        try {
            OpenApiStandards.from(spec)
                    .checkIdempotency()
                    .mutationOperationsIncludeIdempotencyKey()
                    .validate();
        } catch (OpenApiValidationException e) {
            assertThat(e.getViolations()).isNotEmpty();
            assertThat(e.getViolations().get(0).ruleName())
                    .isEqualTo("mutationOperationsIncludeIdempotencyKey");
        }

        // Test Bulk Operations violations
        try {
            OpenApiStandards.from(spec).checkBulkOperations().bulkOperationsSupported().validate();
        } catch (OpenApiValidationException e) {
            assertThat(e.getViolations()).isNotEmpty();
            assertThat(e.getViolations().get(0).ruleName()).isEqualTo("bulkOperationsSupported");
        }
    }

    @Test
    void shouldValidatePartialAdvancedFeatureAdoption() {
        // API that implements only some advanced features
        var standards = OpenApiStandards.from(BASE_PATH + "partial-advanced-api.yaml");

        // Has HATEOAS but not bulk operations
        standards.checkHateoas().includesLinkRelations().validate();

        // Has idempotency keys but not all documentation
        standards.checkIdempotency().mutationOperationsIncludeIdempotencyKey().validate();
    }

    @Test
    void shouldValidateLegacyApiUpgradedWithAdvancedFeatures() {
        // Legacy API that was enhanced with Phase 6 features
        var standards = OpenApiStandards.from(BASE_PATH + "legacy-upgraded-api.yaml");

        // Old endpoints without advanced features shouldn't fail
        // New endpoints should have advanced features
        standards.checkHateoas().includesLinkRelations().validate();
        standards.checkIdempotency().postCreationSupportsIdempotency().validate();
    }

    @Test
    void shouldValidateAdvancedFeaturesInMicroserviceArchitecture() {
        // Microservice API following advanced REST patterns
        var standards = OpenApiStandards.from(BASE_PATH + "microservice-api.yaml");

        // Service mesh with HATEOAS for service discovery
        standards.checkHateoas().linksFollowRFC8288().validate();

        // Idempotent operations for retry resilience
        standards.checkIdempotency().idempotentOperationsDocumented().validate();

        // Bulk operations for efficiency
        standards.checkBulkOperations().bulkResponsesIncludeItemResults().validate();
    }

    @Test
    void shouldValidateAdvancedApiWithAllStandardsPhases() {
        // Comprehensive validation across all phases
        var standards = OpenApiStandards.from(BASE_PATH + "complete-advanced-api.yaml");

        // Phase 6: Advanced standards - focus of this integration test
        standards.checkHateoas().includesLinkRelations().validate();
        standards.checkIdempotency().mutationOperationsIncludeIdempotencyKey().validate();
        standards.checkBulkOperations().bulkOperationsSupported().validate();

        // All Phase 6 rules should pass
        standards.checkHateoas().linksFollowRFC8288().validate();
        standards.checkHateoas().paginationIncludesLinkRelations().validate();
        standards.checkIdempotency().idempotentOperationsDocumented().validate();
        standards.checkIdempotency().postCreationSupportsIdempotency().validate();
        standards.checkBulkOperations().bulkRequestsHaveLimits().validate();
        standards.checkBulkOperations().bulkResponsesIncludeItemResults().validate();
        standards.checkBulkOperations().bulkOperationsSupportPartialSuccess().validate();
    }

    @Test
    void shouldValidateAdvancedApiMaturityLevel3() {
        // Richardson Maturity Model Level 3 (HATEOAS)
        var standards = OpenApiStandards.from(BASE_PATH + "complete-advanced-api.yaml");

        // HATEOAS features for Level 3
        standards.checkHateoas().includesLinkRelations().validate();
        standards.checkHateoas().linksFollowRFC8288().validate();
        standards.checkHateoas().paginationIncludesLinkRelations().validate();

        // Idempotency documentation for reliability
        standards.checkIdempotency().idempotentOperationsDocumented().validate();
    }
}
