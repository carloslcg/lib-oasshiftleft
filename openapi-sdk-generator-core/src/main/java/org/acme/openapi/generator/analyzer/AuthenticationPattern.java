package org.acme.openapi.generator.analyzer;

import java.util.Set;

/**
 * Authentication pattern detection result.
 *
 * <p>Manifesto Section 9.1 requires authentication by default. APIs should use standard schemes:
 *
 * <ul>
 *   <li>OAuth 2.0 (preferred for user-facing APIs)
 *   <li>API Keys (acceptable for machine-to-machine)
 *   <li>Bearer tokens (JWT)
 * </ul>
 *
 * @param hasAuthentication true if any authentication scheme is defined
 * @param schemes set of authentication scheme types detected
 * @param requiresAuthByDefault true if global security requirements exist
 */
public record AuthenticationPattern(
        boolean hasAuthentication, Set<String> schemes, boolean requiresAuthByDefault) {

    /**
     * Returns true if OAuth2 authentication is supported.
     *
     * @return true if OAuth2 detected
     */
    public boolean hasOAuth2() {
        return schemes.contains("oauth2");
    }

    /**
     * Returns true if API key authentication is supported.
     *
     * @return true if API key detected
     */
    public boolean hasApiKey() {
        return schemes.contains("apikey");
    }

    /**
     * Returns true if bearer token (JWT) authentication is supported.
     *
     * @return true if bearer token detected
     */
    public boolean hasBearer() {
        return schemes.contains("http") && schemes.contains("bearer");
    }

    /**
     * Creates an AuthenticationPattern for APIs without authentication.
     *
     * @return no authentication pattern
     */
    public static AuthenticationPattern none() {
        return new AuthenticationPattern(false, Set.of(), false);
    }
}
