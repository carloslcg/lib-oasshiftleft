package examples;

import com.inditex.oas.shift.left.rules.RequirementLevel;
import com.inditex.oas.shift.left.standards.ApiConvention;
import com.inditex.oas.shift.left.standards.OasShiftLeft;
import com.inditex.oas.shift.left.standards.ValidationScore;
import com.inditex.oas.shift.left.violations.Violation;
import java.util.List;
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
        OasShiftLeft.fromResource("/petstore-api.yaml")
                .collectionsMustUsePluralNouns()
                .pathSegmentsMustUseKebabCase()
                .pathsMustIncludeVersion()
                .noInlineSchemas()
                .allSchemasNamed()
                .maximumDepth(3)
                .validate();
    }

    @Test
    void shouldConformToHttpMethodSemantics() {
        OasShiftLeft.fromResource("/petstore-api.yaml")
                .getCannotHaveRequestBody()
                .getMustBeSafeAndIdempotent()
                .postCreationReturns201WithLocation()
                .deleteMustBeIdempotent()
                .putMustReplaceEntireResource()
                .patchMustBePartialUpdate()
                .validate();
    }

    @Test
    void shouldConformToStatusCodeStandards() {
        OasShiftLeft.fromResource("/petstore-api.yaml")
                .rateLimitMustIncludeRetryAfter()
                .serviceUnavailableMustIncludeRetryAfter()
                .allErrorResponsesUseStandardSchema()
                .validationErrorsIncludeFieldDetails()
                .validate();
    }

    @Test
    void shouldConformToSecurityStandards() {
        OasShiftLeft.fromResource("/petstore-api.yaml")
                .allEndpointsRequireAuthByDefault()
                .productionServersMustUseHttps()
                .noBasicAuthOverHttp()
                .noSensitiveDataInUrls()
                .validate();
    }

    @Test
    void shouldConformToDocumentationStandards() {
        OasShiftLeft.fromResource("/petstore-api.yaml")
                .infoObjectComplete()
                .allOperationsHaveDescriptions()
                .allOperationsHaveOperationId()
                .allOperationsIncludeExamples()
                .allSchemaPropertiesHaveDescriptions()
                .validate();
    }

    @Test
    void demonstrateComprehensiveValidation() {
        OasShiftLeft.fromResource("/petstore-api.yaml")
                .collectionsMustUsePluralNouns()
                .pathSegmentsMustUseKebabCase()
                .pathsMustIncludeVersion()
                .allSchemasNamed()
                .getMustBeSafeAndIdempotent()
                .postCreationReturns201WithLocation()
                .rateLimitMustIncludeRetryAfter()
                .allErrorResponsesUseStandardSchema()
                .allEndpointsRequireAuthByDefault()
                .productionServersMustUseHttps()
                .noSensitiveDataInUrls()
                .allOperationsHaveOperationId()
                .allSchemaPropertiesHaveDescriptions()
                .validate();
    }

    @Test
    void demonstrateExceptionHandling() {
        OasShiftLeft.fromResource("/petstore-api.yaml")
                .allEndpointsRequireAuthByDefault()
                .except("/health", "/metrics")
                .withJustification("Public monitoring endpoints")
                .validate();
    }

    @Test
    void demonstrateCustomRule() {
        // Add custom organization-specific rules
        OasShiftLeft.fromResource("/petstore-api.yaml")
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
                OasShiftLeft.fromResource("/petstore-api.yaml")
                        .withConvention(ApiConvention.INDITEX);

        var score = builder.score();
        assertThat(score.score()).isEqualTo(100.0);
        assertThat(score.grade()).isGreaterThanOrEqualTo(ValidationScore.Grade.A);
        assertThat(score.grade()).isEqualTo(ValidationScore.Grade.A_PLUS);
        assertThat(builder.getViolations(RequirementLevel.MUST)).isEmpty();
        builder.validateMustOnly();
    }
}
