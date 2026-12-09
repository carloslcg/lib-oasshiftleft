package com.inditex.oas.shift.left.rules;

import io.swagger.v3.oas.models.Operation;
import io.swagger.v3.oas.models.PathItem;
import java.util.LinkedHashMap;
import java.util.Map;

/** Shared traversal helpers for OpenAPI {@link PathItem} operations. */
final class PathItems {

    private PathItems() {}

    /** Returns a map of lowercase HTTP method name to non-null {@link Operation}. */
    static Map<String, Operation> operations(PathItem pathItem) {
        var ops = new LinkedHashMap<String, Operation>();
        if (pathItem == null) {
            return ops;
        }
        putIfPresent(ops, "get", pathItem.getGet());
        putIfPresent(ops, "post", pathItem.getPost());
        putIfPresent(ops, "put", pathItem.getPut());
        putIfPresent(ops, "patch", pathItem.getPatch());
        putIfPresent(ops, "delete", pathItem.getDelete());
        putIfPresent(ops, "head", pathItem.getHead());
        putIfPresent(ops, "options", pathItem.getOptions());
        putIfPresent(ops, "trace", pathItem.getTrace());
        return ops;
    }

    private static void putIfPresent(
            Map<String, Operation> ops, String method, Operation operation) {
        if (operation != null) {
            ops.put(method, operation);
        }
    }
}
