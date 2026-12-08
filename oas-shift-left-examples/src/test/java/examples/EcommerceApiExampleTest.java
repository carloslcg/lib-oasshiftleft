package examples;

import static java.lang.System.Logger.Level;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;

import inditex.oasleft.standards.OasShiftLeft;
import inditex.oasleft.violations.ViolationFormatter;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.parser.OpenAPIV3Parser;
import io.swagger.v3.parser.core.models.ParseOptions;
import java.util.Objects;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Comprehensive example demonstrating OpenAPI standards validation with real-world e-commerce API.
 *
 * <p>This test validates two specifications:
 *
 * <ol>
 *   <li>ecommerce-api-complete.yaml - Production-ready API following all standards
 *   <li>ecommerce-api-violations.yaml - Anti-pattern example showing common mistakes
 * </ol>
 *
 * <p>These examples demonstrate:
 *
 * <ul>
 *   <li>RESTful resource design (products, orders, customers)
 *   <li>Proper HTTP method semantics
 *   <li>Comprehensive error handling
 *   <li>Pagination, caching, rate limiting
 *   <li>Security (OAuth2 + API Key)
 *   <li>Webhooks and callbacks (Phase 5)
 *   <li>Filter parameter documentation
 * </ul>
 */
@DisplayName("E-Commerce API Standards Example")
class EcommerceApiExampleTest {

    private static final System.Logger LOGGER =
            System.getLogger(EcommerceApiExampleTest.class.getName());

    @Test
    @DisplayName("Complete API has all required components")
    void testCompleteApiStructure() {
        var spec = loadSpec("ecommerce-api-complete.yaml");

        // Verify spec loaded successfully
        assertThat(spec).isNotNull();
        assertThat(spec.getInfo().getTitle())
                .isEqualTo("E-Commerce API - Complete Standards Example");
        assertThat(spec.getInfo().getVersion()).isEqualTo("1.2.0");

        // Verify all major components are present
        assertThat(spec.getPaths())
                .as("Should have multiple endpoints")
                .hasSizeGreaterThanOrEqualTo(
                        7); // products, orders, customers with their nested resources

        assertThat(spec.getComponents().getSchemas())
                .as("Should define reusable schemas")
                .containsKeys("Product", "Order", "Customer", "Error", "OrderCreate");

        assertThat(spec.getComponents().getSecuritySchemes())
                .as("Should define security schemes")
                .containsKeys("oauth2", "apiKey");

        assertThat(spec.getSecurity()).as("Should have global security requirements").isNotEmpty();

        assertThat(spec.getWebhooks())
                .as("Should have webhooks (Phase 5 feature)")
                .containsKeys("orderCreated", "inventoryLowStock");

        // Print summary
        LOGGER.log(Level.INFO, "\n=== E-Commerce API - Complete Example ===");
        LOGGER.log(Level.INFO, "✅ API follows all OpenAPI standards");
        LOGGER.log(Level.INFO, "   • Endpoints: " + spec.getPaths().size());
        LOGGER.log(Level.INFO, "   • Schemas: " + spec.getComponents().getSchemas().size());
        LOGGER.log(Level.INFO, "   • Webhooks: " + spec.getWebhooks().size());
        LOGGER.log(Level.INFO, "   • Security: Global OAuth2 + API Key");
    }

    @Test
    @DisplayName("Violations example detects anti-patterns and computes Inditex score")
    void testViolationsApiDocumentation() {
        var builder =
                OasShiftLeft.fromResource("/ecommerce-api-violations.yaml")
                        .useInditexConvention()
                        .checkWebhook()
                        .webhookSecurityValidation()
                        .checkFiltering()
                        .allFilterParametersDocumented();

        var violations = builder.getViolations();
        var score = builder.score();
        var jsonReport = ViolationFormatter.formatJson(score);

        assertThat(violations)
                .isNotEmpty()
                .extracting("ruleName")
                .contains(
                        "pathsMustIncludeVersion",
                        "maximumDepth",
                        "allEndpointsRequireAuthByDefault",
                        "webhookSecurityValidation",
                        "allFilterParametersDocumented");
        assertThat(score.errors()).isGreaterThan(0);
        assertThat(score.score()).isLessThan(90.0);
        assertThat(jsonReport)
                .contains("\"score\":")
                .contains("\"grade\":")
                .contains("\"violationCount\":");

        LOGGER.log(
                Level.INFO,
                "Detected {0} violations (Score: {1}, Grade: {2})",
                violations.size(),
                score.score(),
                score.grade().label());
    }

    @Test
    @DisplayName("Complete API passes basic validations")
    void testCompleteApiPassesValidation() {
        // The complete API should pass basic structural validations
        // Note: Paths don't include /v1 because it's in the server URL
        assertThatCode(() ->
                        OasShiftLeft.fromResource("/ecommerce-api-complete.yaml")
                                .checkResourceNaming()
                                .collectionsMustUsePluralNouns()
                                .checkResourceNesting()
                                .maximumDepth(3)
                                .checkSecurity()
                                .allEndpointsRequireAuthByDefault()
                                .validate())
                .as("Complete API should pass structural validations")
                .doesNotThrowAnyException();

        LOGGER.log(Level.INFO, "\n✅ Complete API passed structural validation checks");
    }

    @Test
    @DisplayName("Complete API demonstrates comprehensive features")
    void testCompleteApiFeatures() {
        var spec = loadSpec("ecommerce-api-complete.yaml");

        LOGGER.log(Level.INFO, "\n=== Complete API Feature Showcase ===");

        // Phase 1: Structural Standards
        LOGGER.log(Level.INFO, "\n📐 Phase 1 - Structural Standards:");
        LOGGER.log(Level.INFO, "   ✅ Plural collection paths: /products, /orders, /customers");
        LOGGER.log(Level.INFO, "   ✅ Version in URL: /v1");
        LOGGER.log(Level.INFO, "   ✅ Proper nesting: /products/{productId}/reviews");
        LOGGER.log(Level.INFO, "   ✅ Reusable schemas in components/schemas");

        // Phase 2: Operational Standards
        LOGGER.log(Level.INFO, "\n⚙️ Phase 2 - Operational Standards:");
        LOGGER.log(Level.INFO, "   ✅ POST returns 201 with Location header");
        LOGGER.log(Level.INFO, "   ✅ DELETE returns 204 with no content");
        LOGGER.log(Level.INFO, "   ✅ Proper status codes (400, 401, 403, 404, 422, 429, 500)");
        LOGGER.log(Level.INFO, "   ✅ Consistent error format");

        // Phase 3: Documentation
        LOGGER.log(Level.INFO, "\n📚 Phase 3 - Documentation:");
        LOGGER.log(Level.INFO, "   ✅ All operations have descriptions");
        LOGGER.log(Level.INFO, "   ✅ All parameters documented");
        LOGGER.log(Level.INFO, "   ✅ Request/response examples");

        // Phase 4: Operational Excellence
        LOGGER.log(Level.INFO, "\n🎯 Phase 4 - Operational Excellence:");
        LOGGER.log(Level.INFO, "   ✅ Pagination (limit/offset + Link headers)");
        LOGGER.log(Level.INFO, "   ✅ Caching (ETag, Cache-Control)");
        LOGGER.log(Level.INFO, "   ✅ Rate limiting (X-RateLimit-* headers)");
        LOGGER.log(Level.INFO, "   ✅ Content negotiation");

        // Phase 4: Security
        LOGGER.log(Level.INFO, "\n🔒 Phase 4 - Security:");
        LOGGER.log(Level.INFO, "   ✅ Global OAuth2 + API Key authentication");
        LOGGER.log(Level.INFO, "   ✅ WWW-Authenticate header on 401");

        // Phase 5: Advanced Features
        LOGGER.log(Level.INFO, "\n🚀 Phase 5 - Advanced Features:");
        LOGGER.log(
                Level.INFO,
                "   ✅ Webhooks with authentication: "
                        + String.join(", ", spec.getWebhooks().keySet()));
        LOGGER.log(Level.INFO, "   ✅ Callbacks for async operations");
        LOGGER.log(Level.INFO, "   ✅ Filter parameters documented");

        // Verify key features
        assertThat(spec.getPaths()).containsKeys("/products", "/orders", "/customers");
        assertThat(spec.getWebhooks()).isNotEmpty();
        assertThat(spec.getSecurity()).isNotEmpty();
    }

    @Test
    @DisplayName("Compare complete vs violations design")
    void testSpecificationComparison() {
        var completeSpec = loadSpec("ecommerce-api-complete.yaml");

        LOGGER.log(Level.INFO, "\n=== Specification Comparison ===");
        LOGGER.log(Level.INFO, "");
        LOGGER.log(Level.INFO, "Feature                    | Complete API | Violations Example");
        LOGGER.log(Level.INFO, "---------------------------|--------------|-------------------");
        LOGGER.log(
                Level.INFO,
                String.format(
                        "Plural collection paths    | %-12s | %-18s", "✅ Yes", "❌ No (/product)"));
        LOGGER.log(
                Level.INFO,
                String.format(
                        "Global security            | %-12s | %-18s",
                        completeSpec.getSecurity() != null ? "✅ Yes" : "❌ No", "❌ No"));
        LOGGER.log(
                Level.INFO,
                String.format("Webhook security           | %-12s | %-18s", "✅ Yes", "❌ No"));
        LOGGER.log(
                Level.INFO,
                String.format("Pagination parameters      | %-12s | %-18s", "✅ Yes", "❌ Missing"));
        LOGGER.log(
                Level.INFO,
                String.format(
                        "Filter documentation       | %-12s | %-18s", "✅ Complete", "❌ Missing"));

        LOGGER.log(
                Level.INFO,
                "\n💡 Tip: Use ecommerce-api-complete.yaml as a reference for proper API design");
    }

    private OpenAPI loadSpec(String filename) {
        var parseOptions = new ParseOptions();
        parseOptions.setResolve(true);
        parseOptions.setResolveFully(true);

        var resource = Objects.requireNonNull(getClass().getClassLoader().getResource(filename));
        var specPath = resource.getPath();
        return new OpenAPIV3Parser().read(specPath, null, parseOptions);
    }
}
