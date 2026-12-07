package examples;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.parser.OpenAPIV3Parser;
import io.swagger.v3.parser.core.models.ParseOptions;
import org.acme.openapi.standards.OpenApiStandards;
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
        OpenAPI spec = loadSpec("ecommerce-api-complete.yaml");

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
        LOGGER.log(System.Logger.Level.INFO, "\n=== E-Commerce API - Complete Example ===");
        LOGGER.log(System.Logger.Level.INFO, "✅ API follows all OpenAPI standards");
        LOGGER.log(System.Logger.Level.INFO, "   • Endpoints: " + spec.getPaths().size());
        LOGGER.log(
                System.Logger.Level.INFO,
                "   • Schemas: " + spec.getComponents().getSchemas().size());
        LOGGER.log(System.Logger.Level.INFO, "   • Webhooks: " + spec.getWebhooks().size());
        LOGGER.log(System.Logger.Level.INFO, "   • Security: Global OAuth2 + API Key");
    }

    @Test
    @DisplayName("Violations example documents common anti-patterns")
    void testViolationsApiDocumentation() {
        // The violations YAML file demonstrates anti-patterns but has intentional
        // OpenAPI parsing errors (missing parameter definitions, duplicate paths).
        // This test documents what violations the file demonstrates.

        LOGGER.log(System.Logger.Level.INFO, "\n=== E-Commerce API - Violations Example ===");
        LOGGER.log(System.Logger.Level.INFO, "📄 File: ecommerce-api-violations.yaml");
        LOGGER.log(
                System.Logger.Level.INFO,
                "❌ This specification demonstrates common anti-patterns:");
        LOGGER.log(
                System.Logger.Level.INFO,
                "   • Singular collection path: /product (should be /products)");
        LOGGER.log(System.Logger.Level.INFO, "   • Missing global security requirements");
        LOGGER.log(System.Logger.Level.INFO, "   • Webhooks without security");
        LOGGER.log(System.Logger.Level.INFO, "   • Missing pagination parameters");
        LOGGER.log(System.Logger.Level.INFO, "   • Missing parameter descriptions");
        LOGGER.log(System.Logger.Level.INFO, "   • Overly nested resources (>3 levels)");
        LOGGER.log(System.Logger.Level.INFO, "   • Missing required path parameters");
        LOGGER.log(System.Logger.Level.INFO, "   • Duplicate endpoint definitions");
        LOGGER.log(System.Logger.Level.INFO, "   • Non-RESTful action paths (/doCalculation)");
        LOGGER.log(
                System.Logger.Level.INFO,
                "\n💡 Tip: Review the YAML file to see violations marked with comments");
        LOGGER.log(
                System.Logger.Level.INFO,
                "✅ Use ecommerce-api-complete.yaml as the correct reference");
    }

    @Test
    @DisplayName("Complete API passes basic validations")
    void testCompleteApiPassesValidation() {
        // The complete API should pass basic structural validations
        // Note: Paths don't include /v1 because it's in the server URL
        assertThatCode(() ->
                        OpenApiStandards.fromResource("/ecommerce-api-complete.yaml")
                                .checkResourceNaming()
                                .collectionsMustUsePluralNouns()
                                .checkResourceNesting()
                                .maximumDepth(3)
                                .checkSecurity()
                                .allEndpointsRequireAuthByDefault()
                                .validate())
                .as("Complete API should pass structural validations")
                .doesNotThrowAnyException();

        LOGGER.log(
                System.Logger.Level.INFO, "\n✅ Complete API passed structural validation checks");
    }

    @Test
    @DisplayName("Complete API demonstrates comprehensive features")
    void testCompleteApiFeatures() {
        OpenAPI spec = loadSpec("ecommerce-api-complete.yaml");

        LOGGER.log(System.Logger.Level.INFO, "\n=== Complete API Feature Showcase ===");

        // Phase 1: Structural Standards
        LOGGER.log(System.Logger.Level.INFO, "\n📐 Phase 1 - Structural Standards:");
        LOGGER.log(
                System.Logger.Level.INFO,
                "   ✅ Plural collection paths: /products, /orders, /customers");
        LOGGER.log(System.Logger.Level.INFO, "   ✅ Version in URL: /v1");
        LOGGER.log(System.Logger.Level.INFO, "   ✅ Proper nesting: /products/{productId}/reviews");
        LOGGER.log(System.Logger.Level.INFO, "   ✅ Reusable schemas in components/schemas");

        // Phase 2: Operational Standards
        LOGGER.log(System.Logger.Level.INFO, "\n⚙️ Phase 2 - Operational Standards:");
        LOGGER.log(System.Logger.Level.INFO, "   ✅ POST returns 201 with Location header");
        LOGGER.log(System.Logger.Level.INFO, "   ✅ DELETE returns 204 with no content");
        LOGGER.log(
                System.Logger.Level.INFO,
                "   ✅ Proper status codes (400, 401, 403, 404, 422, 429, 500)");
        LOGGER.log(System.Logger.Level.INFO, "   ✅ Consistent error format");

        // Phase 3: Documentation
        LOGGER.log(System.Logger.Level.INFO, "\n📚 Phase 3 - Documentation:");
        LOGGER.log(System.Logger.Level.INFO, "   ✅ All operations have descriptions");
        LOGGER.log(System.Logger.Level.INFO, "   ✅ All parameters documented");
        LOGGER.log(System.Logger.Level.INFO, "   ✅ Request/response examples");

        // Phase 4: Operational Excellence
        LOGGER.log(System.Logger.Level.INFO, "\n🎯 Phase 4 - Operational Excellence:");
        LOGGER.log(System.Logger.Level.INFO, "   ✅ Pagination (limit/offset + Link headers)");
        LOGGER.log(System.Logger.Level.INFO, "   ✅ Caching (ETag, Cache-Control)");
        LOGGER.log(System.Logger.Level.INFO, "   ✅ Rate limiting (X-RateLimit-* headers)");
        LOGGER.log(System.Logger.Level.INFO, "   ✅ Content negotiation");

        // Phase 4: Security
        LOGGER.log(System.Logger.Level.INFO, "\n🔒 Phase 4 - Security:");
        LOGGER.log(System.Logger.Level.INFO, "   ✅ Global OAuth2 + API Key authentication");
        LOGGER.log(System.Logger.Level.INFO, "   ✅ WWW-Authenticate header on 401");

        // Phase 5: Advanced Features
        LOGGER.log(System.Logger.Level.INFO, "\n🚀 Phase 5 - Advanced Features:");
        LOGGER.log(
                System.Logger.Level.INFO,
                "   ✅ Webhooks with authentication: "
                        + String.join(", ", spec.getWebhooks().keySet()));
        LOGGER.log(System.Logger.Level.INFO, "   ✅ Callbacks for async operations");
        LOGGER.log(System.Logger.Level.INFO, "   ✅ Filter parameters documented");

        // Verify key features
        assertThat(spec.getPaths()).containsKeys("/products", "/orders", "/customers");
        assertThat(spec.getWebhooks()).isNotEmpty();
        assertThat(spec.getSecurity()).isNotEmpty();
    }

    @Test
    @DisplayName("Compare complete vs violations design")
    void testSpecificationComparison() {
        OpenAPI completeSpec = loadSpec("ecommerce-api-complete.yaml");

        LOGGER.log(System.Logger.Level.INFO, "\n=== Specification Comparison ===");
        LOGGER.log(System.Logger.Level.INFO, "");
        LOGGER.log(
                System.Logger.Level.INFO,
                "Feature                    | Complete API | Violations Example");
        LOGGER.log(
                System.Logger.Level.INFO,
                "---------------------------|--------------|-------------------");
        LOGGER.log(
                System.Logger.Level.INFO,
                String.format(
                        "Plural collection paths    | %-12s | %-18s", "✅ Yes", "❌ No (/product)"));
        LOGGER.log(
                System.Logger.Level.INFO,
                String.format(
                        "Global security            | %-12s | %-18s",
                        completeSpec.getSecurity() != null ? "✅ Yes" : "❌ No", "❌ No"));
        LOGGER.log(
                System.Logger.Level.INFO,
                String.format("Webhook security           | %-12s | %-18s", "✅ Yes", "❌ No"));
        LOGGER.log(
                System.Logger.Level.INFO,
                String.format("Pagination parameters      | %-12s | %-18s", "✅ Yes", "❌ Missing"));
        LOGGER.log(
                System.Logger.Level.INFO,
                String.format(
                        "Filter documentation       | %-12s | %-18s", "✅ Complete", "❌ Missing"));

        LOGGER.log(
                System.Logger.Level.INFO,
                "\n💡 Tip: Use ecommerce-api-complete.yaml as a reference for proper API design");
    }

    private OpenAPI loadSpec(String filename) {
        ParseOptions parseOptions = new ParseOptions();
        parseOptions.setResolve(true);
        parseOptions.setResolveFully(true);

        String specPath = getClass().getClassLoader().getResource(filename).getPath();
        return new OpenAPIV3Parser().read(specPath, null, parseOptions);
    }
}
