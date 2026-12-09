package com.inditex.oas.shift.left.parser;

/** Exception thrown when OpenAPI spec cannot be parsed. */
public class OasParseException extends RuntimeException {
    public OasParseException(String message) {
        super(message);
    }

    public OasParseException(String message, Throwable cause) {
        super(message, cause);
    }
}
