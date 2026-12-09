package com.inditex.oas.shift.left.rules;

import io.swagger.v3.oas.models.media.Schema;

/** Helper methods for inspecting OpenAPI 3.0 and 3.1 {@link Schema} type declarations. */
final class Schemas {

    private Schemas() {}

    /**
     * Returns the primary type of a schema, supporting both OpenAPI 3.0 ({@code type}) and OpenAPI
     * 3.1 ({@code types}, skipping {@code "null"} when another type is present).
     */
    static String primaryType(Schema<?> schema) {
        if (schema == null) {
            return null;
        }
        if (schema.getType() != null) {
            return schema.getType();
        }
        var types = schema.getTypes();
        if (types == null || types.isEmpty()) {
            return null;
        }
        return types.stream()
                .filter(type -> !"null".equals(type))
                .findFirst()
                .orElse(types.iterator().next());
    }

    /** Returns true if the schema declares the given type in either OpenAPI 3.0 or 3.1 format. */
    static boolean hasType(Schema<?> schema, String expectedType) {
        if (schema == null || expectedType == null) {
            return false;
        }
        if (expectedType.equals(schema.getType())) {
            return true;
        }
        var types = schema.getTypes();
        return types != null && types.contains(expectedType);
    }

    /**
     * Returns true if the schema represents a collection response: either a root {@code array}
     * schema or an Inditex wrapped object schema containing a {@code data} array property.
     */
    static boolean isCollectionSchema(Schema<?> schema) {
        if (schema == null) {
            return false;
        }
        if (hasType(schema, "array")) {
            return true;
        }
        if (schema.getProperties() == null) {
            return false;
        }
        var dataProp = (Schema<?>) schema.getProperties().get("data");
        return hasType(dataProp, "array");
    }
}
