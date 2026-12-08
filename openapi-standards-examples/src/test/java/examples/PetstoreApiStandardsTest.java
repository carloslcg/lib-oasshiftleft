package examples;

import java.util.List;
import org.acme.openapi.rules.RequirementLevel;
import org.acme.openapi.standards.ApiConvention;
import org.acme.openapi.standards.OpenApiStandards;
import org.acme.openapi.standards.ValidationScore;
import org.acme.openapi.violations.Violation;
import org.assertj.core.api.WithAssertions;
import org.junit.jupiter.api.Test;

/**
 * Comprehensive examples demonstrating OpenAPI Standards validation framework.
 *
 * <p>This test class showcases Phase 1 and Phase 2 validation rules across multiple categories:
 * structural, operational, security, and documentation standards.
 */
class PetstoreApiStandardsTest implements WithAssertions {

    @Test
    void shouldConformToStructuralStandards() {
        // Phase 1 & 2: Structural standards validation
        OpenApiStandards.fromResource("/petstore-api.yaml")
                // Resource naming conventions
                .checkResourceNaming()
                .collectionsMustUsePluralNouns()
                .checkResourceNaming()
                .pathSegmentsMustUseKebabCase()

                // API versioning
                .checkVersioning()

                // Schema modeling
                .checkSchema()
                .noInlineSchemas()
                .checkSchema()
                .allSchemasNamed()

                // Resource nesting depth
                .checkResourceNesting()
                .maximumDepth(3)
                .validate();
    }

    @Test
    void shouldConformToHttpMethodSemantics() {
        // Phase 2: HTTP method semantics validation
        OpenApiStandards.fromResource("/petstore-api.yaml")
                // GET operation rules
                .checkHttpMethods()
                .getCannotHaveRequestBody()
                .checkHttpMethods()
                .getMustBeSafeAndIdempotent()

                // POST operation rules
                .checkHttpMethods()
                .postCreationReturns201WithLocation()

                // DELETE operation rules
                .checkHttpMethods()
                .deleteMustBeIdempotent()

                // PUT vs PATCH semantics
                .checkHttpMethods()
                .putMustReplaceEntireResource()
                .checkHttpMethods()
                .patchMustBePartialUpdate()
                .validate();
    }

    @Test
    void shouldConformToStatusCodeStandards() {
        // Phase 2: Status code usage validation
        OpenApiStandards.fromResource("/petstore-api.yaml")
                // Rate limiting
                .checkStatusCodes()
                .rateLimitMustIncludeRetryAfter()

                // Service availability
                .checkStatusCodes()
                .serviceUnavailableMustIncludeRetryAfter()

                // Error format consistency
                .checkErrorFormat()
                .allErrorResponsesUseStandardSchema()
                .checkErrorFormat()
                .validationErrorsIncludeFieldDetails()
                .validate();
    }

    @Test
    void shouldConformToSecurityStandards() {
        // Phase 1 & 2: Security standards validation
        OpenApiStandards.fromResource("/petstore-api.yaml")
                // Authentication requirements
                .checkSecurity()
                .allEndpointsRequireAuthByDefault()

                // HTTPS enforcement
                .checkSecurity()
                .productionServersMustUseHttps()

                // Secure authentication methods
                .checkSecurity()
                .noBasicAuthOverHttp()

                // Sensitive data protection
                .checkSecurity()
                .noSensitiveDataInUrls()
                .validate();
    }

    @Test
    void shouldConformToDocumentationStandards() {
        // Phase 1 & 2: Documentation quality validation
        OpenApiStandards.fromResource("/petstore-api.yaml")
                // API metadata completeness
                .checkDocumentation()
                .infoObjectComplete()

                // Operation documentation
                .checkDocumentation()
                .allOperationsHaveDescriptions()
                .checkDocumentation()
                .allOperationsHaveOperationId()
                .checkDocumentation()
                .allOperationsIncludeExamples()

                // Schema documentation
                .checkDocumentation()
                .allSchemaPropertiesHaveDescriptions()
                .validate();
    }

    @Test
    void demonstrateComprehensiveValidation() {
        // All standards in a single test
        OpenApiStandards.fromResource("/petstore-api.yaml")
                // Structural
                .checkResourceNaming()
                .collectionsMustUsePluralNouns()
                .checkResourceNaming()
                .pathSegmentsMustUseKebabCase()
                .checkVersioning()
                .checkSchema()
                .allSchemasNamed()

                // Operational
                .checkHttpMethods()
                .getMustBeSafeAndIdempotent()
                .checkHttpMethods()
                .postCreationReturns201WithLocation()
                .checkStatusCodes()
                .rateLimitMustIncludeRetryAfter()
                .checkErrorFormat()
                .allErrorResponsesUseStandardSchema()

                // Security
                .checkSecurity()
                .allEndpointsRequireAuthByDefault()
                .checkSecurity()
                .productionServersMustUseHttps()
                .checkSecurity()
                .noSensitiveDataInUrls()

                // Documentation
                .checkDocumentation()
                .allOperationsHaveOperationId()
                .checkDocumentation()
                .allSchemaPropertiesHaveDescriptions()
                .validate();
    }

    @Test
    void demonstrateExceptionHandling() {
        // Allow exceptions for specific paths (useful for legacy APIs)
        OpenApiStandards.fromResource("/petstore-api.yaml")
                .checkSecurity()
                .allEndpointsRequireAuthByDefault()
                .except("/health", "/metrics")
                .withJustification("Public monitoring endpoints")
                .validate();
    }

    @Test
    void demonstrateCustomRule() {
        // Add custom organization-specific rules
        OpenApiStandards.fromResource("/petstore-api.yaml")
                .checkCustom(
                        "apiVersionMustBeV1",
                        spec -> {
                            var version =
                                    spec.getInfo() != null ? spec.getInfo().getVersion() : null;
                            if (version == null || !version.startsWith("1.")) {
                                return List.of(
                                        new Violation(
                                                "apiVersionMustBeV1",
                                                "API version must be 1.x for compatibility",
                                                "info.version",
                                                String.valueOf(version),
                                                "1.0.0",
                                                "Update version to 1.x range"));
                            }
                            return List.of();
                        })
                .validate();
    }

    @Test
    void demonstrateInditexConventionAndScoring() {
        var builder =
                OpenApiStandards.fromResource("/petstore-api.yaml")
                        .withConvention(ApiConvention.INDITEX);

        var score = builder.score();
        assertThat(score.score()).isEqualTo(100.0);
        assertThat(score.grade()).isEqualTo(ValidationScore.Grade.A_PLUS);
        assertThat(builder.getViolations(RequirementLevel.MUST)).isEmpty();
        builder.validateMustOnly();
    }
}
