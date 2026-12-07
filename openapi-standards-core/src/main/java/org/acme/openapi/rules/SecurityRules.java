package org.acme.openapi.rules;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.Operation;
import io.swagger.v3.oas.models.PathItem;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import java.util.ArrayList;
import java.util.List;
import org.acme.openapi.violations.Violation;

/** Security validation rules. */
public final class SecurityRules {

    private SecurityRules() {}

    /** Validates that production servers use HTTPS. */
    public static final class HttpsRequiredRule implements ValidationRule {

        @Override
        public List<Violation> validate(OpenAPI spec) {
            var violations = new ArrayList<Violation>();

            if (spec.getServers() == null || spec.getServers().isEmpty()) {
                return violations;
            }

            for (var server : spec.getServers()) {
                var url = server.getUrl();
                if (url != null && url.startsWith("http://")) {
                    violations.add(
                            new Violation(
                                    name(),
                                    description(),
                                    "servers",
                                    url,
                                    url.replace("http://", "https://"),
                                    "Use HTTPS for production servers"));
                }
            }

            return violations;
        }

        @Override
        public String name() {
            return "productionServersMustUseHttps";
        }

        @Override
        public String description() {
            return "Production servers MUST use HTTPS (TLS 1.2+)";
        }
    }

    /** Validates that endpoints require authentication by default. */
    public static final class AuthenticationRequiredRule implements ValidationRule {

        @Override
        public List<Violation> validate(OpenAPI spec) {
            var violations = new ArrayList<Violation>();

            if (spec.getPaths() == null) {
                return violations;
            }

            for (var entry : spec.getPaths().entrySet()) {
                var path = entry.getKey();
                var pathItem = entry.getValue();

                violations.addAll(checkOperation(path, "GET", pathItem.getGet(), spec));
                violations.addAll(checkOperation(path, "POST", pathItem.getPost(), spec));
                violations.addAll(checkOperation(path, "PUT", pathItem.getPut(), spec));
                violations.addAll(checkOperation(path, "DELETE", pathItem.getDelete(), spec));
                violations.addAll(checkOperation(path, "PATCH", pathItem.getPatch(), spec));
            }

            return violations;
        }

        private List<Violation> checkOperation(
                String path, String method, Operation operation, OpenAPI spec) {
            var violations = new ArrayList<Violation>();

            if (operation == null) {
                return violations;
            }

            var hasAuth = hasAuthentication(operation, spec);

            if (!hasAuth) {
                violations.add(
                        new Violation(
                                name(),
                                description(),
                                "paths." + path + "." + method.toLowerCase(),
                                "No authentication required",
                                "Authentication required",
                                "Add security requirement or explicitly mark as public with empty security array"));
            }

            return violations;
        }

        private boolean hasAuthentication(Operation operation, OpenAPI spec) {
            // Check operation-level security
            if (operation.getSecurity() != null) {
                // Empty array [] means explicitly no auth required
                if (operation.getSecurity().isEmpty()) {
                    return true; // Explicitly marked as public
                }
                // Has security requirements
                return !operation.getSecurity().stream().allMatch(SecurityRequirement::isEmpty);
            }

            // Check global security
            if (spec.getSecurity() != null && !spec.getSecurity().isEmpty()) {
                return true;
            }

            return false;
        }

        @Override
        public String name() {
            return "allEndpointsRequireAuthByDefault";
        }

        @Override
        public String description() {
            return "All endpoints MUST require authentication by default";
        }
    }

    /** Validates that HTTP Basic authentication is not used over unencrypted connections. */
    public static final class NoBasicAuthOverHttpRule implements ValidationRule {

        @Override
        public List<Violation> validate(OpenAPI spec) {
            var violations = new ArrayList<Violation>();

            if (spec.getComponents() == null || spec.getComponents().getSecuritySchemes() == null) {
                return violations;
            }

            // Check if any server uses HTTP (not HTTPS)
            var hasHttpServer = false;
            if (spec.getServers() != null) {
                for (var server : spec.getServers()) {
                    if (server.getUrl() != null && server.getUrl().startsWith("http://")) {
                        hasHttpServer = true;
                        break;
                    }
                }
            }

            if (!hasHttpServer) {
                return violations; // All servers use HTTPS, Basic auth is acceptable
            }

            // Check for Basic auth schemes when HTTP servers are present
            for (var entry : spec.getComponents().getSecuritySchemes().entrySet()) {
                var schemeName = entry.getKey();
                var scheme = entry.getValue();

                if (scheme.getType() == SecurityScheme.Type.HTTP
                        && "basic".equalsIgnoreCase(scheme.getScheme())) {
                    violations.add(
                            new Violation(
                                    name(),
                                    description(),
                                    "components.securitySchemes." + schemeName,
                                    "HTTP Basic authentication with HTTP server",
                                    "Use HTTPS servers or switch to Bearer token authentication",
                                    "Remove Basic auth scheme or ensure all servers use HTTPS"));
                }
            }

            return violations;
        }

        @Override
        public String name() {
            return "noBasicAuthOverHttp";
        }

        @Override
        public String description() {
            return "MUST NOT use HTTP Basic authentication over unencrypted connections";
        }
    }

    /** Validates that sensitive data is not included in URLs. */
    public static final class NoSensitiveDataInUrlsRule implements ValidationRule {

        private static final String[] SENSITIVE_KEYWORDS = {
            "apikey",
            "api_key",
            "api-key",
            "token",
            "secret",
            "password",
            "pwd",
            "credential",
            "auth",
            "ssn",
            "social",
            "credit",
            "card",
            "cvv",
            "pin"
        };

        @Override
        public List<Violation> validate(OpenAPI spec) {
            var violations = new ArrayList<Violation>();

            if (spec.getPaths() == null) {
                return violations;
            }

            for (var pathEntry : spec.getPaths().entrySet()) {
                var path = pathEntry.getKey();
                var pathItem = pathEntry.getValue();

                // Check path segments for sensitive keywords
                if (containsSensitiveKeyword(path)) {
                    violations.add(
                            new Violation(
                                    name(),
                                    description(),
                                    "paths." + path,
                                    "Path contains sensitive keyword",
                                    "Use headers for sensitive data",
                                    "Move sensitive data to request headers (e.g., Authorization)"));
                }

                // Check query parameters
                violations.addAll(checkPathItemParameters(path, pathItem));
            }

            return violations;
        }

        private List<Violation> checkPathItemParameters(String path, PathItem pathItem) {
            var violations = new ArrayList<Violation>();

            if (pathItem.getParameters() != null) {
                for (var param : pathItem.getParameters()) {
                    if (param.getIn() != null
                            && (param.getIn().equals("query") || param.getIn().equals("path"))
                            && containsSensitiveKeyword(param.getName())) {
                        violations.add(
                                new Violation(
                                        name(),
                                        description(),
                                        "paths." + path + ".parameters." + param.getName(),
                                        "Parameter contains sensitive keyword: " + param.getName(),
                                        "Use headers for sensitive data",
                                        "Move parameter to request header"));
                    }
                }
            }

            return violations;
        }

        private boolean containsSensitiveKeyword(String value) {
            if (value == null) {
                return false;
            }

            var lowerValue = value.toLowerCase();
            for (var keyword : SENSITIVE_KEYWORDS) {
                if (lowerValue.contains(keyword)) {
                    return true;
                }
            }

            return false;
        }

        @Override
        public String name() {
            return "noSensitiveDataInUrls";
        }

        @Override
        public String description() {
            return "MUST NOT include sensitive data in URLs (query parameters or path segments)";
        }
    }
}
