package examples;

import org.acme.openapi.junit5.OpenApiSpec;
import org.acme.openapi.junit5.ValidateStandards;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

/**
 * Examples demonstrating JUnit5 Extension usage for OpenAPI Standards validation.
 *
 * <p>The {@link org.acme.openapi.junit5.OpenApiStandardsExtension} provides annotation-driven
 * validation that runs automatically before your tests.
 *
 * <p>Benefits:
 *
 * <ul>
 *   <li>✅ Simple annotation-based configuration
 *   <li>✅ Automatic validation before test execution
 *   <li>✅ Selective validation (choose which categories to check)
 *   <li>✅ Exception support (exclude specific endpoints with justification)
 *   <li>✅ Class-level or method-level annotations
 * </ul>
 */
@DisplayName("JUnit5 Extension Usage Examples")
class JUnit5ExtensionExampleTest {

    private static final System.Logger LOGGER =
            System.getLogger(JUnit5ExtensionExampleTest.class.getName());

    // Example 1: Complete API Validation

    @Nested
    @DisplayName("Example 1: Complete API Validation")
    @OpenApiSpec("/petstore-api.yaml")
    @ValidateStandards(all = true)
    class CompleteValidationExample {

        @Test
        @DisplayName("Validates all standards automatically before test runs")
        void testApiCompliance() {
            // The OpenAPI spec is automatically validated before this test runs
            // If violations are found, the test fails with detailed error messages
            // If validation passes, your test executes normally
            LOGGER.log(System.Logger.Level.INFO, "✅ Petstore API meets all standards!");
        }

        @Test
        @DisplayName("All tests in this class use the same validation")
        void testAnotherFeature() {
            // Class-level annotations apply to ALL tests in the class
            // Validation runs once before all tests (efficient!)
            LOGGER.log(
                    System.Logger.Level.INFO, "✅ Validation already passed, testing features...");
        }
    }

    // Example 2: Selective Validation

    @Nested
    @DisplayName("Example 2: Selective Validation")
    class SelectiveValidationExample {

        @Test
        @OpenApiSpec("/petstore-api.yaml")
        @ValidateStandards(structural = true, security = true)
        @DisplayName("Validates only structural and security standards")
        void testStructuralAndSecurity() {
            // Only checks:
            // - Structural: resource naming, versioning, schemas
            // - Security: HTTPS, authentication, sensitive data
            LOGGER.log(System.Logger.Level.INFO, "✅ Structural and security standards met!");
        }

        @Test
        @OpenApiSpec("/petstore-api.yaml")
        @ValidateStandards(operational = true)
        @DisplayName("Validates only operational standards")
        void testOperationalStandards() {
            // Only checks:
            // - Operational: HTTP methods, status codes, pagination, caching
            LOGGER.log(System.Logger.Level.INFO, "✅ Operational standards met!");
        }

        @Test
        @OpenApiSpec("/petstore-api.yaml")
        @ValidateStandards(documentation = true)
        @DisplayName("Validates only documentation standards")
        void testDocumentationStandards() {
            // Only checks:
            // - Documentation: info object, descriptions, operation IDs, examples
            LOGGER.log(System.Logger.Level.INFO, "✅ Documentation standards met!");
        }
    }

    // Example 3: Exception Handling

    @Nested
    @DisplayName("Example 3: Exception Handling")
    class ExceptionHandlingExample {

        @Test
        @OpenApiSpec("/petstore-api.yaml")
        @ValidateStandards(
                security = true,
                except = {"/v1/pets"},
                justification = "Public pet listing endpoint")
        @DisplayName("Allows justified exceptions for specific paths")
        void testWithExceptions() {
            // Specific endpoints are excluded from security checks
            // Justification is documented in the annotation
            LOGGER.log(
                    System.Logger.Level.INFO, "✅ Security validated with documented exceptions!");
        }

        @Test
        @OpenApiSpec("/petstore-api.yaml")
        @ValidateStandards(
                security = true,
                except = {"/v1/pets/*"})
        @DisplayName("Supports wildcard path patterns")
        void testWithWildcardExceptions() {
            // All paths matching /v1/pets/* are excluded
            LOGGER.log(System.Logger.Level.INFO, "✅ Wildcard exceptions applied!");
        }
    }

    // Example 4: Method-Level vs Class-Level Annotations

    @Nested
    @DisplayName("Example 4: Class-Level Annotations")
    @OpenApiSpec("/petstore-api.yaml")
    @ValidateStandards(all = true)
    class ClassLevelAnnotationExample {

        @Test
        @DisplayName("Test 1 - uses class-level validation")
        void test1() {
            // Class-level annotations are validated ONCE before all tests
            // This is more efficient for multiple tests
            LOGGER.log(System.Logger.Level.INFO, "✅ Test 1 passed!");
        }

        @Test
        @DisplayName("Test 2 - reuses class-level validation")
        void test2() {
            // No re-validation needed, uses cached results
            LOGGER.log(System.Logger.Level.INFO, "✅ Test 2 passed!");
        }
    }

    @Nested
    @DisplayName("Example 4: Method-Level Annotations")
    class MethodLevelAnnotationExample {

        @Test
        @OpenApiSpec("/petstore-api.yaml")
        @ValidateStandards(structural = true)
        @DisplayName("Test with structural validation only")
        void testStructural() {
            // Method-level annotations override class-level
            // Validation runs before THIS specific test
            LOGGER.log(System.Logger.Level.INFO, "✅ Structural validation passed!");
        }

        @Test
        @OpenApiSpec("/petstore-api.yaml")
        @ValidateStandards(operational = true)
        @DisplayName("Test with same spec but different validation")
        void testOperationalSameSpec() {
            // Each test can validate with different rules
            LOGGER.log(System.Logger.Level.INFO, "✅ Operational validation passed!");
        }
    }

    // Example 5: Real-World Use Cases

    @Nested
    @DisplayName("Example 5: Real-World Use Cases")
    class RealWorldExamples {

        @Test
        @OpenApiSpec("/petstore-api.yaml")
        @ValidateStandards(all = true)
        @DisplayName("Pre-deployment API contract verification")
        void testApiContractBeforeDeployment() {
            // Run this test in your CI/CD pipeline before deployment
            // Ensures your API spec meets all organizational standards
            // Fails the build if standards are violated
            LOGGER.log(System.Logger.Level.INFO, "✅ API contract verified, safe to deploy!");
        }

        @Test
        @OpenApiSpec("/petstore-api.yaml")
        @ValidateStandards(
                security = true,
                except = {"/v1/pets"},
                justification = "Public pet catalog endpoint")
        @DisplayName("Security audit with documented public endpoints")
        void testSecurityAudit() {
            // Validate security standards across entire API
            // Document public endpoints with clear justification
            // Generates audit trail in test reports
            LOGGER.log(System.Logger.Level.INFO, "✅ Security audit passed!");
        }

        @Test
        @OpenApiSpec("/petstore-api.yaml")
        @ValidateStandards(documentation = true)
        @DisplayName("Documentation quality gate")
        void testDocumentationQuality() {
            // Ensure all endpoints, parameters, and responses are documented
            // Enforce documentation standards in code review process
            // Block merges if documentation is incomplete
            LOGGER.log(System.Logger.Level.INFO, "✅ Documentation quality verified!");
        }
    }

    // Example 6: TDD Workflow

    @Nested
    @DisplayName("Example 6: TDD Workflow")
    class TDDWorkflowExample {

        @Test
        @OpenApiSpec("/petstore-api.yaml")
        @ValidateStandards(
                structural = true,
                operational = true,
                security = true,
                documentation = true)
        @DisplayName("Step 1: Define API standards as tests")
        void step1_defineStandards() {
            // Start with this test BEFORE implementing your API
            // The test will fail initially, showing which standards are violated
            // This is your TDD "red" phase
            LOGGER.log(System.Logger.Level.INFO, "✅ Standards defined!");
        }

        @Test
        @OpenApiSpec("/petstore-api.yaml")
        @ValidateStandards(all = true)
        @DisplayName("Step 2: Iteratively fix violations")
        void step2_fixViolations() {
            // Modify your OpenAPI spec to fix violations
            // Re-run this test to see progress
            // When all violations are fixed, test passes (TDD "green" phase)
            LOGGER.log(System.Logger.Level.INFO, "✅ All violations fixed!");
        }

        @Test
        @OpenApiSpec("/petstore-api.yaml")
        @ValidateStandards(all = true)
        @DisplayName("Step 3: Keep standards enforced")
        void step3_maintainStandards() {
            // Keep this test in your suite
            // Prevents regression - any new violations fail the test
            // Maintains API quality over time
            LOGGER.log(System.Logger.Level.INFO, "✅ Standards maintained!");
        }
    }

    @Nested
    @DisplayName("Example 7: Default Inditex Convention & Composed Annotations")
    @OpenApiSpec("/petstore-api.yaml")
    class DefaultInditexConventionExample {

        @Test
        @ValidateStandards
        @DisplayName(
                "Validates against ApiConvention.INDITEX by default with class-level @OpenApiSpec")
        void shouldValidateWithDefaultInditexConvention() {
            LOGGER.log(
                    System.Logger.Level.INFO,
                    "✅ Petstore API conforms to default Inditex convention!");
        }
    }
}
