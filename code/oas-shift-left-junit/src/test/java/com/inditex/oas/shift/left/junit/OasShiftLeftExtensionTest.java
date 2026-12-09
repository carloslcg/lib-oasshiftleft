package com.inditex.oas.shift.left.junit;

import com.inditex.oas.shift.left.parser.OasParseException;
import com.inditex.oas.shift.left.standards.ApiConvention;
import com.inditex.oas.shift.left.standards.ValidationScore;
import com.inditex.oas.shift.left.violations.OasValidationException;
import io.swagger.v3.oas.models.OpenAPI;
import java.nio.file.Path;
import org.assertj.core.api.WithAssertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.RepeatedTest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInfo;

/**
 * Comprehensive tests for {@link ValidateOas} and {@link OasShiftLeftExtension}.
 *
 * <p>Validates single-annotation usage (without needing {@code @Test} on {@code @ValidateOas}
 * methods), class-level shared specifications, selective category validation, conventions, and path
 * exceptions.
 */
@DisplayName("OAS<< JUnit Extension Tests")
class OasShiftLeftExtensionTest implements WithAssertions {

    @Nested
    @DisplayName("Valid API Compliance Tests (Zero @Test Boilerplate)")
    class ValidApiTests {

        @ValidateOas
        @DisplayName("should auto-discover default openapi.yml with zero arguments")
        void shouldAutoDiscoverDefaultOpenApiYml(
                ValidationScore score, OpenAPI spec, TestInfo testInfo) {
            assertThat(score.grade()).isEqualTo(ValidationScore.Grade.A_PLUS);
            assertThat(spec.getInfo().getTitle()).isEqualTo("Petstore API");
            assertThat(testInfo.getDisplayName()).contains("openapi.yml");
        }

        @ValidateOas(value = "/fixtures/valid-api.yaml", all = true)
        @DisplayName("all=true should enforce the full Inditex convention suite")
        void shouldEnforceFullInditexSuiteOnAllTrue(ValidationScore score) {
            assertThat(score.totalRules()).isGreaterThanOrEqualTo(51);
            assertThat(score.grade()).isEqualTo(ValidationScore.Grade.A_PLUS);
        }

        @ValidateOas(
                value = "/fixtures/invalid-api.yaml",
                documentation = true,
                mustOnly = true,
                except = {".*"},
                justification = "Allow warnings while testing mustOnly")
        @DisplayName("should support mustOnly mode in @ValidateOas")
        void shouldSupportMustOnlyMode(ValidationScore score) {
            assertThat(score.errors()).isZero();
        }

        @ValidateOas(value = "/fixtures/valid-api.yaml", minGrade = ValidationScore.Grade.A)
        @DisplayName("should pass when score meets or exceeds minGrade")
        void shouldPassWhenMeetingMinGrade(ValidationScore score) {
            assertThat(score.grade().isAtLeast(ValidationScore.Grade.A)).isTrue();
        }

        @ValidateOas(value = "/fixtures/valid-api.yaml", structural = true)
        @DisplayName("should pass structural validation for compliant API")
        void shouldPassStructuralValidation() {}

        @ValidateOas(value = "/fixtures/valid-api.yaml", operational = true)
        @DisplayName("should pass operational validation for compliant API")
        void shouldPassOperationalValidation() {}

        @ValidateOas(value = "/fixtures/valid-api.yaml", security = true)
        @DisplayName("should pass security validation for compliant API")
        void shouldPassSecurityValidation() {}

        @ValidateOas(value = "/fixtures/valid-api.yaml", documentation = true)
        @DisplayName("should pass documentation validation for compliant API")
        void shouldPassDocumentationValidation() {}

        @ValidateOas(value = "/fixtures/valid-api.yaml", all = true)
        @DisplayName("should pass all validations for compliant API")
        void shouldPassAllValidations() {}

        @ValidateOas(
                value = "/fixtures/valid-api.yaml",
                baseline = "/fixtures/valid-api.yaml",
                structural = true)
        @DisplayName("should pass baseline compatibility check when no breaking changes exist")
        void shouldPassBaselineValidation() {}
    }

    @Nested
    @DisplayName("Selective Validation Tests")
    class SelectiveValidationTests {

        @ValidateOas(value = "/fixtures/valid-api.yaml", structural = true, operational = false)
        @DisplayName("should validate only structural when specified")
        void shouldValidateOnlyStructural() {}

        @ValidateOas(value = "/fixtures/valid-api.yaml", security = true, documentation = true)
        @DisplayName("should validate multiple categories when specified")
        void shouldValidateMultipleCategories() {}

        @ValidateOas(
                value = "/fixtures/valid-api.yaml",
                structural = true,
                operational = true,
                security = true,
                documentation = true)
        @DisplayName("should validate all categories when all specified individually")
        void shouldValidateAllCategoriesIndividually() {}
    }

    @Nested
    @DisplayName("Exception Handling Tests")
    class ExceptionHandlingTests {

        @ValidateOas(
                value = "/fixtures/valid-api.yaml",
                security = true,
                except = {"/health", "/metrics"},
                justification = "Public monitoring endpoints")
        @DisplayName("should apply exceptions for specified paths")
        void shouldApplyExceptions() {}

        @ValidateOas(
                value = "/fixtures/valid-api.yaml",
                security = true,
                except = {"/v1/users"})
        @DisplayName("should support exceptions without justification")
        void shouldSupportExceptionsWithoutJustification() {}

        @ValidateOas(
                value = "/fixtures/invalid-api.yaml",
                structural = true,
                except = {"/*"},
                justification = "Legacy API excepted from structural checks")
        @DisplayName("should apply exceptions to structural rules")
        void shouldApplyExceptionsToStructuralRules() {}
    }

    @Nested
    @ValidateOas("/fixtures/valid-api.yaml")
    @DisplayName("Composed Class + Method @ValidateOas Tests")
    class ComposedAnnotationTests {

        @ValidateOas(structural = true)
        @DisplayName("should inherit class-level spec path when method omits value")
        void shouldComposeClassSpecWithMethodStandards() {}

        @ValidateOas(
                value = "/fixtures/valid-api.yaml",
                resolveReferences = false,
                structural = true)
        @DisplayName("should honor resolveReferences=false on @ValidateOas")
        void shouldHonorResolveReferencesFalse() {}

        @ValidateOas(
                value = "/fixtures/invalid-api.yaml",
                advanced = true,
                except = {"/*"})
        @DisplayName("should support advanced=true category with exceptions")
        void shouldSupportAdvancedCategory() {}

        @ValidateOas(
                value = "/fixtures/invalid-api.yaml",
                except = {".*"},
                justification = "Default Inditex convention applied when no category flags set")
        @DisplayName("should apply Inditex convention by default when no category flags are set")
        void shouldApplyInditexConventionByDefault() {}

        @ValidateOas(
                value = "/fixtures/invalid-api.yaml",
                except = {".*"})
        @DisplayName("should apply Inditex convention with except and empty justification")
        void shouldApplyInditexConventionWithEmptyJustification() {}

        @ValidateOas(
                value = "/fixtures/invalid-api.yaml",
                structural = true,
                except = {".*"})
        @DisplayName("should apply category rules with except and empty justification")
        void shouldApplyCategoryRulesWithEmptyJustification() {}
    }

    @Nested
    @ValidateOas(value = "/fixtures/valid-api.yaml", all = true)
    @DisplayName("Class-Level @ValidateOas Tests")
    class ClassLevelAnnotationTests {

        @Test
        @DisplayName("should validate once per class and inject ValidationScore into @Test")
        void testOne(ValidationScore score) {
            assertThat(score.grade()).isEqualTo(ValidationScore.Grade.A_PLUS);
        }

        @Test
        @DisplayName("should reuse validation results across methods")
        void testTwo() {}

        @RepeatedTest(1)
        @DisplayName("should trigger class-level validation for @RepeatedTest templates")
        void shouldSupportRepeatedTest() {}

        @ValidateOas(structural = true)
        @DisplayName("should inherit class spec path when method overrides category")
        void shouldInheritClassSpec() {}
    }

    @Nested
    @ValidateOas(
            value = "/fixtures/invalid-api.yaml",
            except = {"/*"},
            justification = "Shared class-level waiver")
    @DisplayName("Inherited Class-Level Waiver Tests")
    class InheritedWaiverTests {

        @ValidateOas(structural = true)
        @DisplayName("should inherit class-level except and justification on method override")
        void shouldInheritClassLevelExceptAndJustification() {}
    }

    @Nested
    @DisplayName("Method-Level Override Tests")
    class MethodLevelOverrideTests {

        @ValidateOas(value = "/fixtures/valid-api.yaml", structural = true)
        @DisplayName("should validate with method-level annotations")
        void shouldValidateWithMethodLevelAnnotations() {}

        @Test
        @DisplayName("should fail fast when convention=NONE and no categories are enabled")
        void shouldFailFastWhenNoRulesConfigured() throws Exception {
            var method = DisabledHolder.class.getDeclaredMethod("disabledValidation");
            var annotation = method.getAnnotation(ValidateOas.class);
            var extension = new OasShiftLeftExtension();

            assertThatThrownBy(() ->
                            extension.performValidation(
                                    OasShiftLeftExtension.ResolvedConfig.from(annotation, null)))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessageContaining("No validation rules registered");

            var minGradeAnn =
                    DisabledHolder.class
                            .getDeclaredMethod("minGradeTooHigh")
                            .getAnnotation(ValidateOas.class);
            assertThatThrownBy(() ->
                            extension.performValidation(
                                    OasShiftLeftExtension.ResolvedConfig.from(minGradeAnn, null)))
                    .isInstanceOf(OasValidationException.class)
                    .hasMessageContaining("Expected minimum grade A+");

            var mustOnlyFailAnn =
                    DisabledHolder.class
                            .getDeclaredMethod("mustOnlyWithErrors")
                            .getAnnotation(ValidateOas.class);
            assertThatThrownBy(() ->
                            extension.performValidation(
                                    OasShiftLeftExtension.ResolvedConfig.from(
                                            mustOnlyFailAnn, null)))
                    .isInstanceOf(OasValidationException.class);

            var strictFailAnn =
                    DisabledHolder.class
                            .getDeclaredMethod("strictFailure")
                            .getAnnotation(ValidateOas.class);
            assertThatThrownBy(() ->
                            extension.performValidation(
                                    OasShiftLeftExtension.ResolvedConfig.from(strictFailAnn, null)))
                    .isInstanceOf(OasValidationException.class)
                    .hasMessageContaining("Score:");

            var baselineFailAnn =
                    DisabledHolder.class
                            .getDeclaredMethod("baselineBreakingFailure")
                            .getAnnotation(ValidateOas.class);
            assertThatThrownBy(() ->
                            extension.performValidation(
                                    OasShiftLeftExtension.ResolvedConfig.from(
                                            baselineFailAnn, null)))
                    .isInstanceOf(OasValidationException.class)
                    .hasMessageContaining("detectBreakingChanges");
        }
    }

    static class DisabledHolder {
        @ValidateOas(value = "/fixtures/invalid-api.yaml", convention = ApiConvention.NONE)
        void disabledValidation() {}

        @ValidateOas(
                value = "/fixtures/invalid-api.yaml",
                minGrade = ValidationScore.Grade.A_PLUS,
                justification = "Release gate")
        void minGradeTooHigh() {}

        @ValidateOas(value = "/fixtures/invalid-api.yaml", mustOnly = true)
        void mustOnlyWithErrors() {}

        @ValidateOas(value = "/fixtures/invalid-api.yaml", structural = true)
        void strictFailure() {}

        @ValidateOas(
                value = "/fixtures/invalid-api.yaml",
                baseline = "/fixtures/valid-api.yaml",
                except = {"/*"})
        void baselineBreakingFailure() {}
    }

    @Nested
    @DisplayName("Spec Loading Tests")
    class SpecLoadingTests {

        @ValidateOas(value = "/fixtures/valid-api.yaml", structural = true)
        @DisplayName("should load spec from classpath resource")
        void shouldLoadFromClasspath() {}

        @ValidateOas(value = "fixtures/valid-api.yaml", structural = true)
        @DisplayName("should load spec from classpath resource without leading slash")
        void shouldLoadFromClasspathWithoutLeadingSlash() {}

        @ValidateOas(value = "classpath:/fixtures/valid-api.yaml", structural = true)
        @DisplayName("should load spec with explicit classpath: prefix")
        void shouldLoadWithClasspathPrefix() {}

        @ValidateOas(
                value = "/fixtures/invalid-api.yaml",
                all = true,
                advanced = true,
                except = {"/*"})
        @DisplayName("should support all=true combined with advanced=true")
        void shouldSupportAllCombinedWithAdvanced() {}

        @ValidateOas(value = "classpath:fixtures/valid-api.yaml", structural = true)
        @DisplayName("should load spec with classpath: prefix without leading slash")
        void shouldLoadWithClasspathPrefixNoLeadingSlash() {}

        @ValidateOas(value = "src/test/resources/fixtures/valid-api.yaml", structural = true)
        @DisplayName("should load spec from relative file path")
        void shouldLoadFromFilePath() {}

        @ValidateOas(value = "file:src/test/resources/fixtures/valid-api.yaml", structural = true)
        @DisplayName("should load spec with explicit file: prefix")
        void shouldLoadWithFilePrefix() {}

        @Test
        @DisplayName("should load spec from absolute filesystem path starting with /")
        void shouldLoadFromAbsoluteFilePath() {
            var absolutePath =
                    Path.of("src/test/resources/fixtures/valid-api.yaml")
                            .toAbsolutePath()
                            .toString();
            var extension = new OasShiftLeftExtension();
            var builder = extension.loadSpec(absolutePath, true);
            assertThat(builder.getSpec().getInfo().getTitle()).isEqualTo("Valid Test API");

            assertThatThrownBy(() -> extension.loadSpec("http://127.0.0.1:1/spec.yaml", true))
                    .isInstanceOf(OasParseException.class);
        }
    }

    @Nested
    @DisplayName("Integration Tests")
    class IntegrationTests {

        @ValidateOas(value = "/fixtures/valid-api.yaml", all = true)
        @DisplayName("should integrate with JUnit test lifecycle")
        void shouldIntegrateWithJUnit() {}

        @ValidateOas(value = "/fixtures/valid-api.yaml", all = true)
        @DisplayName("should work with AssertJ assertions")
        void shouldWorkWithAssertJ() {
            assertThat(true).isTrue();
        }

        @ValidateOas(value = "/fixtures/valid-api.yaml", all = true)
        @DisplayName("should support nested test classes")
        void shouldSupportNestedTests() {}
    }
}
