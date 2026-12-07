package org.acme.openapi.runtime;

import java.net.URI;
import java.util.Optional;

/**
 * Response wrapper for 201 Created responses with Location header.
 *
 * <p>Manifesto Section 3.2 specifies that POST operations creating resources SHOULD return 201
 * Created with a Location header pointing to the created resource URI.
 *
 * <p>Example usage:
 *
 * <pre>{@code
 * UsersApi api = new UsersApi();
 * User newUser = new User("john@example.com", "John", "Doe");
 *
 * // Create resource and get location
 * CreatedResponse<User> response = api.createUser(newUser);
 * User createdUser = response.getData();
 * URI location = response.getLocation().orElseThrow();
 *
 * System.out.println("Created user at: " + location);
 * // Output: Created user at: /v1/users/550e8400-e29b-41d4-a716-446655440000
 * }</pre>
 *
 * @param <T> the type of created resource
 * @param data the created resource data
 * @param location URI of the created resource from Location header
 */
public record CreatedResponse<T>(T data, Optional<URI> location) {

    /**
     * Creates a 201 Created response with data and location.
     *
     * @param data the created resource
     * @param location the resource URI
     * @param <T> the type of data
     * @return new CreatedResponse
     */
    public static <T> CreatedResponse<T> of(T data, URI location) {
        return new CreatedResponse<>(data, Optional.ofNullable(location));
    }

    /**
     * Creates a 201 Created response with data and location from string.
     *
     * @param data the created resource
     * @param location the resource URI as string
     * @param <T> the type of data
     * @return new CreatedResponse
     */
    public static <T> CreatedResponse<T> of(T data, String location) {
        URI uri = location != null ? URI.create(location) : null;
        return new CreatedResponse<>(data, Optional.ofNullable(uri));
    }

    /**
     * Creates a 201 Created response with data but no location.
     *
     * <p>Used when API doesn't follow manifesto recommendation for Location header.
     *
     * @param data the created resource
     * @param <T> the type of data
     * @return new CreatedResponse without location
     */
    public static <T> CreatedResponse<T> withoutLocation(T data) {
        return new CreatedResponse<>(data, Optional.empty());
    }

    /**
     * Gets the created resource data.
     *
     * @return the data
     */
    public T getData() {
        return data;
    }

    /**
     * Gets the Location URI if present.
     *
     * @return location URI
     */
    public Optional<URI> getLocation() {
        return location;
    }

    /**
     * Checks if location header was provided.
     *
     * @return true if Location header is present
     */
    public boolean hasLocation() {
        return location.isPresent();
    }

    /**
     * Gets the resource ID extracted from location URI.
     *
     * <p>Assumes the ID is the last path segment (e.g., /v1/users/123 → "123").
     *
     * @return resource ID if extractable
     */
    public Optional<String> getResourceId() {
        return location.map(URI::getPath)
                .map(
                        path -> {
                            String[] segments = path.split("/");
                            return segments.length > 0 ? segments[segments.length - 1] : null;
                        });
    }
}
