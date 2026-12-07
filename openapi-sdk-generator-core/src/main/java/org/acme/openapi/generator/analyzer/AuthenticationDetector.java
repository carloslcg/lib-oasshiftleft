package org.acme.openapi.generator.analyzer;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Detects authentication patterns in OpenAPI specifications.
 *
 * <p>Manifesto Section 9.1 requires authentication by default for API security. This detector
 * identifies:
 *
 * <ul>
 *   <li><b>OAuth 2.0</b>: Preferred for user-facing APIs
 *   <li><b>API Keys</b>: Acceptable for machine-to-machine communication
 *   <li><b>Bearer tokens</b>: JWT-based authentication
 *   <li><b>HTTP Basic/Digest</b>: Simple authentication schemes
 * </ul>
 *
 * <p>The detector also checks if authentication is required by default (global security
 * requirements).
 *
 * <p>Example manifesto-compliant authentication:
 *
 * <pre>{@code
 * components:
 *   securitySchemes:
 *     oauth2:
 *       type: oauth2
 *       flows:
 *         authorizationCode:
 *           authorizationUrl: https://auth.example.com/oauth/authorize
 *           tokenUrl: https://auth.example.com/oauth/token
 *           scopes:
 *             read: Read access
 *             write: Write access
 *     apiKey:
 *       type: apiKey
 *       in: header
 *       name: X-API-Key
 *
 * security:
 *   - oauth2: [read, write]
 *   - apiKey: []
 * }</pre>
 *
 * @see AuthenticationPattern
 */
public final class AuthenticationDetector {

    private AuthenticationDetector() {
        // Utility class
    }

    /**
     * Detects authentication patterns in the OpenAPI specification.
     *
     * <p>Analyzes security schemes and global security requirements.
     *
     * @param spec the OpenAPI specification to analyze
     * @return authentication pattern detection result
     */
    public static AuthenticationPattern detect(OpenAPI spec) {
        if (spec == null
                || spec.getComponents() == null
                || spec.getComponents().getSecuritySchemes() == null) {
            return AuthenticationPattern.none();
        }

        Map<String, SecurityScheme> securitySchemes = spec.getComponents().getSecuritySchemes();
        Set<String> schemes = analyzeSecuritySchemes(securitySchemes);

        boolean requiresAuthByDefault = hasGlobalSecurityRequirements(spec);

        return new AuthenticationPattern(!schemes.isEmpty(), schemes, requiresAuthByDefault);
    }

    /**
     * Analyzes security schemes and extracts scheme types.
     *
     * @param securitySchemes map of security scheme definitions
     * @return set of normalized scheme type names
     */
    private static Set<String> analyzeSecuritySchemes(Map<String, SecurityScheme> securitySchemes) {
        Set<String> schemes = new HashSet<>();

        for (SecurityScheme scheme : securitySchemes.values()) {
            if (scheme.getType() != null) {
                String type = scheme.getType().toString().toLowerCase();
                schemes.add(type);

                // For HTTP schemes, also track the specific scheme (bearer, basic, etc.)
                if ("http".equals(type) && scheme.getScheme() != null) {
                    schemes.add(scheme.getScheme().toLowerCase());
                }
            }
        }

        return schemes;
    }

    /**
     * Checks if the specification has global security requirements.
     *
     * <p>Global security requirements mean authentication is required by default for all operations
     * unless explicitly overridden.
     *
     * @param spec the OpenAPI specification
     * @return true if global security requirements exist
     */
    private static boolean hasGlobalSecurityRequirements(OpenAPI spec) {
        List<SecurityRequirement> globalSecurity = spec.getSecurity();
        return globalSecurity != null && !globalSecurity.isEmpty();
    }
}
