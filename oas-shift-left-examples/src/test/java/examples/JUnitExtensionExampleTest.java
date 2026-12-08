package examples;

import static java.lang.System.Logger.Level;
import static org.assertj.core.api.Assertions.assertThat;

import inditex.oasleft.junit.OasShiftLeftExtension;
import inditex.oasleft.junit.ValidateOas;
import inditex.oasleft.standards.ValidationScore;
import io.swagger.v3.oas.models.OpenAPI;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

/**
 * Examples demonstrating single-annotation {@link ValidateOas} usage for OpenAPI Shift-Left ({@code
 * OAS<<}) validation.
 *
 * <p>{@link ValidateOas} is meta-annotated with {@link Test} and {@link OasShiftLeftExtension}, so
 * test methods only need a single {@code @ValidateOas} annotation—no separate {@code @Test}
 * required.
 */
@DisplayName("OAS<< JUnit Extension Usage Examples")
class JUnitExtensionExampleTest {

    private static final System.Logger LOGGER =
            System.getLogger(JUnitExtensionExampleTest.class.getName());

    @Nested
    @DisplayName("Example 1: Zero-Argument Default Validation (No File Path, No @Test Needed)")
    class DefaultInditexConventionExample {

        @ValidateOas
        @DisplayName("Auto-discovers openapi.yml and validates against ApiConvention.INDITEX")
        void shouldValidateWithDefaultOpenApiFileAndInditexConvention() {
            LOGGER.log(
                    Level.INFO,
                    "✅ Default openapi.yml conforms to ApiConvention.INDITEX automatically!");
        }
    }

    @Nested
    @DisplayName("Example 2: Class-Level Complete API Validation")
    @ValidateOas(value = "/petstore-api.yaml", all = true)
    class CompleteValidationExample {

        @Test
        @DisplayName("Validates all standards automatically before test runs")
        void testApiCompliance() {
            LOGGER.log(Level.INFO, "✅ Petstore API meets all standards!");
        }

        @Test
        @DisplayName("All tests in this class reuse the class-level validation")
        void testAnotherFeature() {
            LOGGER.log(Level.INFO, "✅ Validation already passed, testing features...");
        }
    }

    @Nested
    @DisplayName("Example 3: Selective Validation (Single Annotation per Test)")
    class SelectiveValidationExample {

        @ValidateOas(value = "/petstore-api.yaml", structural = true, security = true)
        @DisplayName("Validates only structural and security standards")
        void testStructuralAndSecurity() {
            LOGGER.log(Level.INFO, "✅ Structural and security standards met!");
        }

        @ValidateOas(value = "/petstore-api.yaml", operational = true)
        @DisplayName("Validates only operational standards")
        void testOperationalStandards() {
            LOGGER.log(Level.INFO, "✅ Operational standards met!");
        }

        @ValidateOas(value = "/petstore-api.yaml", documentation = true)
        @DisplayName("Validates only documentation standards")
        void testDocumentationStandards() {
            LOGGER.log(Level.INFO, "✅ Documentation standards met!");
        }
    }

    @Nested
    @DisplayName("Example 4: Exception Handling")
    class ExceptionHandlingExample {

        @ValidateOas(
                value = "/petstore-api.yaml",
                security = true,
                except = {"/v1/pets"},
                justification = "Public pet listing endpoint")
        @DisplayName("Allows justified exceptions for specific paths")
        void testWithExceptions() {
            LOGGER.log(Level.INFO, "✅ Security validated with documented exceptions!");
        }

        @ValidateOas(
                value = "/petstore-api.yaml",
                security = true,
                except = {"/v1/pets/*"})
        @DisplayName("Supports wildcard path patterns")
        void testWithWildcardExceptions() {
            LOGGER.log(Level.INFO, "✅ Wildcard exceptions applied!");
        }
    }

    @Nested
    @DisplayName("Example 5: Shared Spec at Class Level + Method Overrides")
    @ValidateOas("/petstore-api.yaml")
    class SharedSpecOverrideExample {

        @ValidateOas(structural = true)
        @DisplayName("Inherits /petstore-api.yaml from class and checks structural rules")
        void testStructural() {
            LOGGER.log(Level.INFO, "✅ Structural validation passed!");
        }

        @ValidateOas(operational = true)
        @DisplayName("Inherits /petstore-api.yaml from class and checks operational rules")
        void testOperationalSameSpec() {
            LOGGER.log(Level.INFO, "✅ Operational validation passed!");
        }
    }

    @Nested
    @DisplayName("Example 6: Real-World Use Cases")
    class RealWorldExamples {

        @ValidateOas(value = "/petstore-api.yaml", all = true)
        @DisplayName("Pre-deployment API contract verification")
        void testApiContractBeforeDeployment() {
            LOGGER.log(Level.INFO, "✅ API contract verified, safe to deploy!");
        }

        @ValidateOas(
                value = "/petstore-api.yaml",
                security = true,
                except = {"/v1/pets"},
                justification = "Public pet catalog endpoint")
        @DisplayName("Security audit with documented public endpoints")
        void testSecurityAudit() {
            LOGGER.log(Level.INFO, "✅ Security audit passed!");
        }

        @ValidateOas(value = "/petstore-api.yaml", documentation = true)
        @DisplayName("Documentation quality gate")
        void testDocumentationQuality() {
            LOGGER.log(Level.INFO, "✅ Documentation quality verified!");
        }
    }

    @Nested
    @DisplayName("Example 7: TDD Workflow")
    class TDDWorkflowExample {

        @ValidateOas(
                value = "/petstore-api.yaml",
                structural = true,
                operational = true,
                security = true,
                documentation = true)
        @DisplayName("Step 1: Define API standards as tests")
        void step1_defineStandards() {
            LOGGER.log(Level.INFO, "✅ Standards defined!");
        }

        @ValidateOas(value = "/petstore-api.yaml", all = true)
        @DisplayName("Step 2: Iteratively fix violations")
        void step2_fixViolations() {
            LOGGER.log(Level.INFO, "✅ All violations fixed!");
        }

        @ValidateOas(value = "/petstore-api.yaml", all = true)
        @DisplayName("Step 3: Keep standards enforced")
        void step3_maintainStandards() {
            LOGGER.log(Level.INFO, "✅ Standards maintained!");
        }
    }

    @Nested
    @DisplayName("Example 8: Grade Gates, MUST-Only Mode & Score Injection")
    class GradeGateAndInjectionExample {

        @ValidateOas(
                value = "/petstore-api.yaml",
                mustOnly = true,
                minGrade = ValidationScore.Grade.A)
        @DisplayName("Enforces zero MUST errors, Grade >= A, and injects ValidationScore & OpenAPI")
        void shouldEnforceReleaseGateAndInjectScore(ValidationScore score, OpenAPI spec) {
            assertThat(score.errors()).isZero();
            assertThat(score.grade()).isGreaterThanOrEqualTo(ValidationScore.Grade.A);
            assertThat(spec.getInfo().getTitle()).isNotBlank();
            LOGGER.log(
                    Level.INFO,
                    "✅ {0} scored {1}/100 (Grade {2})",
                    spec.getInfo().getTitle(),
                    score.score(),
                    score.grade().label());
        }
    }
}
