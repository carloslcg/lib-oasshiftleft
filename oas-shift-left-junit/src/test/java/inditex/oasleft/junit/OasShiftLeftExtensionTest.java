package inditex.oasleft.junit;

import inditex.oasleft.standards.ApiConvention;
import java.nio.file.Path;
import org.assertj.core.api.WithAssertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.RepeatedTest;
import org.junit.jupiter.api.Test;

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
        void shouldAutoDiscoverDefaultOpenApiYml() {}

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
        @DisplayName("should validate once per class, not per method")
        void testOne() {}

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
        }
    }

    static class DisabledHolder {
        @ValidateOas(value = "/fixtures/invalid-api.yaml", convention = ApiConvention.NONE)
        void disabledValidation() {}
    }

    @Nested
    @DisplayName("Spec Loading Tests")
    class SpecLoadingTests {

        @ValidateOas(value = "/fixtures/valid-api.yaml", structural = true)
        @DisplayName("should load spec from classpath resource")
        void shouldLoadFromClasspath() {}

        @ValidateOas(value = "classpath:/fixtures/valid-api.yaml", structural = true)
        @DisplayName("should load spec with explicit classpath: prefix")
        void shouldLoadWithClasspathPrefix() {}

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
            var builder = new OasShiftLeftExtension().loadSpec(absolutePath, true);
            assertThat(builder.getSpec().getInfo().getTitle()).isEqualTo("Valid Test API");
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
