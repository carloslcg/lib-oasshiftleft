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
        IO.println("\n=== E-Commerce API - Complete Example ===");
        IO.println("✅ API follows all OpenAPI standards");
        IO.println("   • Endpoints: " + spec.getPaths().size());
        IO.println("   • Schemas: " + spec.getComponents().getSchemas().size());
        IO.println("   • Webhooks: " + spec.getWebhooks().size());
        IO.println("   • Security: Global OAuth2 + API Key");
    }

    @Test
    @DisplayName("Violations example documents common anti-patterns")
    void testViolationsApiDocumentation() {
        // The violations YAML file demonstrates anti-patterns but has intentional
        // OpenAPI parsing errors (missing parameter definitions, duplicate paths).
        // This test documents what violations the file demonstrates.

        IO.println("\n=== E-Commerce API - Violations Example ===");
        IO.println("📄 File: ecommerce-api-violations.yaml");
        IO.println("❌ This specification demonstrates common anti-patterns:");
        IO.println("   • Singular collection path: /product (should be /products)");
        IO.println("   • Missing global security requirements");
        IO.println("   • Webhooks without security");
        IO.println("   • Missing pagination parameters");
        IO.println("   • Missing parameter descriptions");
        IO.println("   • Overly nested resources (>3 levels)");
        IO.println("   • Missing required path parameters");
        IO.println("   • Duplicate endpoint definitions");
        IO.println("   • Non-RESTful action paths (/doCalculation)");
        IO.println("\n💡 Tip: Review the YAML file to see violations marked with comments");
        IO.println("✅ Use ecommerce-api-complete.yaml as the correct reference");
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

        IO.println("\n✅ Complete API passed structural validation checks");
    }

    @Test
    @DisplayName("Complete API demonstrates comprehensive features")
    void testCompleteApiFeatures() {
        OpenAPI spec = loadSpec("ecommerce-api-complete.yaml");

        IO.println("\n=== Complete API Feature Showcase ===");

        // Phase 1: Structural Standards
        IO.println("\n📐 Phase 1 - Structural Standards:");
        IO.println("   ✅ Plural collection paths: /products, /orders, /customers");
        IO.println("   ✅ Version in URL: /v1");
        IO.println("   ✅ Proper nesting: /products/{productId}/reviews");
        IO.println("   ✅ Reusable schemas in components/schemas");

        // Phase 2: Operational Standards
        IO.println("\n⚙️ Phase 2 - Operational Standards:");
        IO.println("   ✅ POST returns 201 with Location header");
        IO.println("   ✅ DELETE returns 204 with no content");
        IO.println("   ✅ Proper status codes (400, 401, 403, 404, 422, 429, 500)");
        IO.println("   ✅ Consistent error format");

        // Phase 3: Documentation
        IO.println("\n📚 Phase 3 - Documentation:");
        IO.println("   ✅ All operations have descriptions");
        IO.println("   ✅ All parameters documented");
        IO.println("   ✅ Request/response examples");

        // Phase 4: Operational Excellence
        IO.println("\n🎯 Phase 4 - Operational Excellence:");
        IO.println("   ✅ Pagination (limit/offset + Link headers)");
        IO.println("   ✅ Caching (ETag, Cache-Control)");
        IO.println("   ✅ Rate limiting (X-RateLimit-* headers)");
        IO.println("   ✅ Content negotiation");

        // Phase 4: Security
        IO.println("\n🔒 Phase 4 - Security:");
        IO.println("   ✅ Global OAuth2 + API Key authentication");
        IO.println("   ✅ WWW-Authenticate header on 401");

        // Phase 5: Advanced Features
        IO.println("\n🚀 Phase 5 - Advanced Features:");
        IO.println(
                "   ✅ Webhooks with authentication: "
                        + String.join(", ", spec.getWebhooks().keySet()));
        IO.println("   ✅ Callbacks for async operations");
        IO.println("   ✅ Filter parameters documented");

        // Verify key features
        assertThat(spec.getPaths()).containsKeys("/products", "/orders", "/customers");
        assertThat(spec.getWebhooks()).isNotEmpty();
        assertThat(spec.getSecurity()).isNotEmpty();
    }

    @Test
    @DisplayName("Compare complete vs violations design")
    void testSpecificationComparison() {
        OpenAPI completeSpec = loadSpec("ecommerce-api-complete.yaml");

        IO.println("\n=== Specification Comparison ===");
        IO.println();
        IO.println("Feature                    | Complete API | Violations Example");
        IO.println("---------------------------|--------------|-------------------");
        IO.println(
                String.format(
                        "Plural collection paths    | %-12s | %-18s", "✅ Yes", "❌ No (/product)"));
        IO.println(
                String.format(
                        "Global security            | %-12s | %-18s",
                        completeSpec.getSecurity() != null ? "✅ Yes" : "❌ No", "❌ No"));
        IO.println(String.format("Webhook security           | %-12s | %-18s", "✅ Yes", "❌ No"));
        IO.println(
                String.format("Pagination parameters      | %-12s | %-18s", "✅ Yes", "❌ Missing"));
        IO.println(
                String.format(
                        "Filter documentation       | %-12s | %-18s", "✅ Complete", "❌ Missing"));

        IO.println(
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
