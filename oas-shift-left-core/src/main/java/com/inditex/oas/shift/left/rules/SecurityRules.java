package com.inditex.oas.shift.left.rules;

import com.inditex.oas.shift.left.violations.Violation;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.Operation;
import io.swagger.v3.oas.models.PathItem;
import io.swagger.v3.oas.models.parameters.Parameter;
import io.swagger.v3.oas.models.security.OAuthFlow;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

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
                for (var opEntry : PathItems.operations(entry.getValue()).entrySet()) {
                    violations.addAll(
                            checkOperation(path, opEntry.getKey(), opEntry.getValue(), spec));
                }
            }

            return violations;
        }

        private List<Violation> checkOperation(
                String path, String method, Operation operation, OpenAPI spec) {
            var violations = new ArrayList<Violation>();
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
            var hasGlobalSecurity =
                    spec.getSecurity() != null
                            && !spec.getSecurity().isEmpty()
                            && !spec.getSecurity().stream().allMatch(SecurityRequirement::isEmpty);

            // Check operation-level security
            if (operation.getSecurity() != null) {
                if (operation.getSecurity().isEmpty()) {
                    // Overriding global security with security: [] is disallowed unless waived
                    return !hasGlobalSecurity;
                }
                // Has security requirements
                return !operation.getSecurity().stream().allMatch(SecurityRequirement::isEmpty);
            }

            return hasGlobalSecurity;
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
            if (pathItem == null) {
                return violations;
            }
            checkParameters("paths." + path + ".parameters", pathItem.getParameters(), violations);
            PathItems.operations(pathItem)
                    .forEach((method, operation) ->
                            checkParameters(
                                    "paths." + path + "." + method + ".parameters",
                                    operation.getParameters(),
                                    violations));
            return violations;
        }

        private void checkParameters(
                String baseLocation, List<Parameter> parameters, List<Violation> violations) {
            if (parameters == null) {
                return;
            }
            for (var param : parameters) {
                if (param.getIn() != null
                        && (param.getIn().equals("query") || param.getIn().equals("path"))
                        && containsSensitiveKeyword(param.getName())) {
                    violations.add(
                            new Violation(
                                    name(),
                                    description(),
                                    baseLocation + "." + param.getName(),
                                    "Parameter contains sensitive keyword: " + param.getName(),
                                    "Use headers for sensitive data",
                                    "Move parameter to request header"));
                }
            }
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

    /**
     * Rule: OAuth2 security schemes MUST NOT use insecure implicit or password flows (Inditex
     * implicit-grant-oauth2 / resource-owner-password-auth).
     */
    public static final class NoInsecureOAuth2FlowsRule implements ValidationRule {

        @Override
        public List<Violation> validate(OpenAPI spec) {
            var violations = new ArrayList<Violation>();
            if (spec.getComponents() == null || spec.getComponents().getSecuritySchemes() == null) {
                return violations;
            }

            for (var entry : spec.getComponents().getSecuritySchemes().entrySet()) {
                var schemeName = entry.getKey();
                var scheme = entry.getValue();
                if (scheme.getType() != SecurityScheme.Type.OAUTH2 || scheme.getFlows() == null) {
                    continue;
                }
                if (scheme.getFlows().getImplicit() != null) {
                    violations.add(
                            new Violation(
                                    name(),
                                    description(),
                                    "components.securitySchemes." + schemeName + ".flows.implicit",
                                    "OAuth2 implicit grant flow",
                                    "authorizationCode (with PKCE) or clientCredentials flow",
                                    "Replace OAuth2 implicit flow with authorizationCode flow"));
                }
                if (scheme.getFlows().getPassword() != null) {
                    violations.add(
                            new Violation(
                                    name(),
                                    description(),
                                    "components.securitySchemes." + schemeName + ".flows.password",
                                    "OAuth2 resource owner password flow",
                                    "authorizationCode or clientCredentials flow",
                                    "Replace OAuth2 password flow with authorizationCode or clientCredentials"));
                }
            }

            return violations;
        }

        @Override
        public String name() {
            return "noInsecureOAuth2Flows";
        }

        @Override
        public String description() {
            return "OAuth2 security schemes MUST NOT use implicit or resource owner password flows";
        }
    }

    /**
     * Rule: Security schemes MUST NOT use legacy Negotiate or OAuth 1.0 authentication (Inditex
     * negotiate-auth / oauth1-auth).
     */
    public static final class NoLegacyAuthSchemesRule implements ValidationRule {

        @Override
        public List<Violation> validate(OpenAPI spec) {
            var violations = new ArrayList<Violation>();
            if (spec.getComponents() == null || spec.getComponents().getSecuritySchemes() == null) {
                return violations;
            }

            for (var entry : spec.getComponents().getSecuritySchemes().entrySet()) {
                var schemeName = entry.getKey();
                var scheme = entry.getValue();
                var httpScheme = scheme.getScheme();
                if (scheme.getType() == SecurityScheme.Type.HTTP && httpScheme != null) {
                    var lower = httpScheme.toLowerCase();
                    if ("negotiate".equals(lower)
                            || "oauth".equals(lower)
                            || "oauth1".equals(lower)) {
                        violations.add(
                                new Violation(
                                        name(),
                                        description(),
                                        "components.securitySchemes." + schemeName,
                                        "Legacy auth scheme: " + httpScheme,
                                        "Bearer (JWT) or OAuth 2.0 / OpenID Connect",
                                        "Replace legacy '"
                                                + httpScheme
                                                + "' scheme with OAuth 2.0 or Bearer auth"));
                    }
                }
            }

            return violations;
        }

        @Override
        public String name() {
            return "noLegacyAuthSchemes";
        }

        @Override
        public String description() {
            return "Security schemes MUST NOT use legacy Negotiate or OAuth 1.0 authentication";
        }
    }

    /**
     * Rule: HTTP security schemes MUST use IANA-registered authentication schemes (Inditex
     * allowed-auth-methods).
     */
    public static final class OnlyIanaAuthSchemesRule implements ValidationRule {

        private static final Set<String> IANA_HTTP_AUTH_SCHEMES =
                Set.of(
                        "basic",
                        "bearer",
                        "concealed-auth",
                        "digest",
                        "dpop",
                        "gnap",
                        "hoba",
                        "mutual",
                        "negotiate",
                        "oauth",
                        "privatetoken",
                        "scram-sha-1",
                        "scram-sha-256",
                        "vapid");

        @Override
        public List<Violation> validate(OpenAPI spec) {
            var violations = new ArrayList<Violation>();
            if (spec.getComponents() == null || spec.getComponents().getSecuritySchemes() == null) {
                return violations;
            }

            for (var entry : spec.getComponents().getSecuritySchemes().entrySet()) {
                var schemeName = entry.getKey();
                var scheme = entry.getValue();
                if (scheme.getType() == SecurityScheme.Type.HTTP) {
                    var httpScheme = scheme.getScheme();
                    if (httpScheme == null
                            || !IANA_HTTP_AUTH_SCHEMES.contains(httpScheme.toLowerCase())) {
                        violations.add(
                                new Violation(
                                        name(),
                                        description(),
                                        "components.securitySchemes." + schemeName,
                                        String.valueOf(httpScheme),
                                        "IANA-registered HTTP authentication scheme (e.g., bearer, basic, dpop)",
                                        "Use a standard IANA HTTP authentication scheme"));
                    }
                }
            }

            return violations;
        }

        @Override
        public String name() {
            return "onlyIanaAuthSchemes";
        }

        @Override
        public String description() {
            return "HTTP security schemes MUST use IANA-registered authentication schemes";
        }
    }

    /**
     * Rule: Global security field MUST NOT contain empty security requirement objects (Inditex
     * security-empty).
     */
    public static final class NoEmptyGlobalSecurityRule implements ValidationRule {

        @Override
        public List<Violation> validate(OpenAPI spec) {
            var violations = new ArrayList<Violation>();
            if (spec.getSecurity() == null) {
                return violations;
            }

            for (var i = 0; i < spec.getSecurity().size(); i++) {
                var req = spec.getSecurity().get(i);
                if (req == null || req.isEmpty()) {
                    violations.add(
                            new Violation(
                                    name(),
                                    description(),
                                    "security[" + i + "]",
                                    "Empty security requirement object {}",
                                    "Named security scheme requirement (e.g., bearerAuth: [])",
                                    "Remove empty {} from global security; override only on specific public operations"));
                }
            }

            return violations;
        }

        @Override
        public String name() {
            return "noEmptyGlobalSecurity";
        }

        @Override
        public String description() {
            return "Global security MUST NOT contain empty security requirement objects";
        }
    }

    /**
     * Rule: OAuth2 scopes referenced in security requirements MUST be declared in securitySchemes
     * (Inditex security-scopes-defined).
     */
    public static final class OAuth2ScopesAreDeclaredRule implements ValidationRule {

        @Override
        public List<Violation> validate(OpenAPI spec) {
            var violations = new ArrayList<Violation>();
            if (spec.getComponents() == null || spec.getComponents().getSecuritySchemes() == null) {
                return violations;
            }

            var schemes = spec.getComponents().getSecuritySchemes();

            if (spec.getSecurity() != null) {
                for (var req : spec.getSecurity()) {
                    checkRequirementScopes("security", req, schemes, violations);
                }
            }

            if (spec.getPaths() != null) {
                for (var pathEntry : spec.getPaths().entrySet()) {
                    var path = pathEntry.getKey();
                    for (var opEntry : PathItems.operations(pathEntry.getValue()).entrySet()) {
                        var method = opEntry.getKey();
                        var operation = opEntry.getValue();
                        if (operation.getSecurity() == null) {
                            continue;
                        }
                        for (var req : operation.getSecurity()) {
                            checkRequirementScopes(
                                    "paths." + path + "." + method + ".security",
                                    req,
                                    schemes,
                                    violations);
                        }
                    }
                }
            }

            return violations;
        }

        private void checkRequirementScopes(
                String location,
                SecurityRequirement req,
                Map<String, SecurityScheme> schemes,
                List<Violation> violations) {
            if (req == null) {
                return;
            }
            for (var entry : req.entrySet()) {
                var schemeName = entry.getKey();
                var requiredScopes = entry.getValue();
                var scheme = schemes.get(schemeName);
                if (scheme == null
                        || scheme.getType() != SecurityScheme.Type.OAUTH2
                        || requiredScopes == null
                        || requiredScopes.isEmpty()) {
                    continue;
                }
                var declaredScopes = collectDeclaredScopes(scheme);
                for (var scope : requiredScopes) {
                    if (!declaredScopes.contains(scope)) {
                        violations.add(
                                new Violation(
                                        name(),
                                        description(),
                                        location + "." + schemeName,
                                        scope,
                                        "Scope declared in components.securitySchemes."
                                                + schemeName,
                                        "Declare scope '"
                                                + scope
                                                + "' in OAuth2 security scheme '"
                                                + schemeName
                                                + "'"));
                    }
                }
            }
        }

        private Set<String> collectDeclaredScopes(SecurityScheme scheme) {
            var scopes = new HashSet<String>();
            var flows = scheme.getFlows();
            if (flows == null) {
                return scopes;
            }
            addFlowScopes(scopes, flows.getAuthorizationCode());
            addFlowScopes(scopes, flows.getClientCredentials());
            addFlowScopes(scopes, flows.getImplicit());
            addFlowScopes(scopes, flows.getPassword());
            return scopes;
        }

        private void addFlowScopes(Set<String> target, OAuthFlow flow) {
            if (flow != null && flow.getScopes() != null) {
                target.addAll(flow.getScopes().keySet());
            }
        }

        @Override
        public String name() {
            return "oauth2ScopesAreDeclared";
        }

        @Override
        public String description() {
            return "OAuth2 scopes referenced in security requirements MUST be declared in securitySchemes";
        }
    }
}
