package com.inditex.oas.shift.left.standards.core;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatNoException;
import static org.assertj.core.api.Assertions.catchThrowableOfType;

import com.inditex.oas.shift.left.standards.ApiConvention;
import com.inditex.oas.shift.left.standards.OasShiftLeft;
import com.inditex.oas.shift.left.standards.ValidationScore;
import com.inditex.oas.shift.left.violations.OasValidationException;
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
                        OasValidationException.class,
                        () ->
                                OasShiftLeft.fromResource("/fixtures/invalid-api.yaml")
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
                        OasShiftLeft.fromResource("/fixtures/invalid-api.yaml")
                                .withConvention(ApiConvention.INDITEX)
                                .except(".*")
                                .withJustification("Legacy specification exempted globally")
                                .validate());
    }

    @Test
    void score_shouldComputeInditexGradeForPerfectAndViolatingSpecs() {
        var perfectScore =
                OasShiftLeft.fromResource("/fixtures/valid-api.yaml")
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
                OasShiftLeft.fromResource("/fixtures/invalid-api.yaml")
                        .checkResourceNaming()
                        .pathSegmentsMustUseKebabCase()
                        .checkDocumentation()
                        .allOperationsIncludeExamples()
                        .score();

        assertThat(warningOnlyScore.score()).isLessThan(100.0).isGreaterThan(0.0);
        assertThat(warningOnlyScore.warnings()).isGreaterThan(0);

        var failingScore =
                OasShiftLeft.fromResource("/fixtures/invalid-api.yaml")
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
                OasShiftLeft.fromResource("/fixtures/invalid-api.yaml")
                        .withConvention(ApiConvention.MANIFESTO)
                        .getViolations();
        assertThat(manifestoViolations).isNotEmpty();

        var noneViolations =
                OasShiftLeft.fromResource("/fixtures/invalid-api.yaml")
                        .withConvention(ApiConvention.NONE)
                        .getViolations();
        assertThat(noneViolations).isEmpty();
    }
}
