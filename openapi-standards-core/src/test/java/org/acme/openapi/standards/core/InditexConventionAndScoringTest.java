package org.acme.openapi.standards.core;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatNoException;
import static org.assertj.core.api.Assertions.catchThrowableOfType;

import org.acme.openapi.standards.ApiConvention;
import org.acme.openapi.standards.OpenApiStandards;
import org.acme.openapi.standards.ValidationScore;
import org.acme.openapi.violations.OpenApiValidationException;
import org.junit.jupiter.api.Test;

/**
 * Tests for {@link ApiConvention} profiles (with {@link ApiConvention#INDITEX} as default) and
 * Inditex-style {@link ValidationScore} calculation (Step 4).
 */
class InditexConventionAndScoringTest {

    @Test
    void useInditexConvention_shouldRegisterInditexRulesAndDetectViolations() {
        var exception =
                catchThrowableOfType(
                        OpenApiValidationException.class,
                        () ->
                                OpenApiStandards.fromResource("/fixtures/invalid-api.yaml")
                                        .useInditexConvention()
                                        .validate());

        assertThat(exception).isNotNull();
        assertThat(exception.getViolations())
                .isNotEmpty()
                .extracting("ruleName")
                .contains("collectionsMustUsePluralNouns", "pathsMustIncludeVersion");
    }

    @Test
    void withConvention_andBuilderLevelExcept_shouldApplyExceptionsAcrossAllConventionRules() {
        assertThatNoException()
                .isThrownBy(() ->
                        OpenApiStandards.fromResource("/fixtures/invalid-api.yaml")
                                .withConvention(ApiConvention.INDITEX)
                                .except(".*")
                                .withJustification("Legacy specification exempted globally")
                                .validate());
    }

    @Test
    void score_shouldComputeInditexGradeForPerfectAndViolatingSpecs() {
        var perfectScore =
                OpenApiStandards.fromResource("/fixtures/valid-api.yaml")
                        .checkResourceNaming()
                        .collectionsMustUsePluralNouns()
                        .checkResourceNaming()
                        .pathSegmentsMustUseKebabCase()
                        .score();

        assertThat(perfectScore.score()).isEqualTo(100.0);
        assertThat(perfectScore.grade()).isEqualTo(ValidationScore.Grade.A_PLUS);
        assertThat(perfectScore.errors()).isZero();
        assertThat(perfectScore.warnings()).isZero();

        var warningOnlyScore =
                OpenApiStandards.fromResource("/fixtures/invalid-api.yaml")
                        .checkResourceNaming()
                        .pathSegmentsMustUseKebabCase()
                        .checkDocumentation()
                        .allOperationsIncludeExamples()
                        .score();

        assertThat(warningOnlyScore.score()).isLessThan(100.0).isGreaterThan(0.0);
        assertThat(warningOnlyScore.warnings()).isGreaterThan(0);

        var failingScore =
                OpenApiStandards.fromResource("/fixtures/invalid-api.yaml")
                        .useInditexConvention()
                        .score();

        assertThat(failingScore.errors()).isGreaterThan(0);
        assertThat(failingScore.score()).isLessThan(90.0);
        assertThat(failingScore.grade()).isNotEqualTo(ValidationScore.Grade.A_PLUS);

        for (var grade : ValidationScore.Grade.values()) {
            assertThat(grade.label()).isNotBlank();
            assertThat(grade.description()).isNotBlank();
        }
    }

    @Test
    void withConvention_shouldSupportManifestoAndNoneConventions() {
        var manifestoViolations =
                OpenApiStandards.fromResource("/fixtures/invalid-api.yaml")
                        .withConvention(ApiConvention.MANIFESTO)
                        .getViolations();
        assertThat(manifestoViolations).isNotEmpty();

        var noneViolations =
                OpenApiStandards.fromResource("/fixtures/invalid-api.yaml")
                        .withConvention(ApiConvention.NONE)
                        .getViolations();
        assertThat(noneViolations).isEmpty();
    }
}
