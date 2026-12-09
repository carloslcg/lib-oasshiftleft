package com.inditex.oas.shift.left.parser;

/** Exception thrown when an OpenAPI specification cannot be discovered or parsed. */
public class OasParseException extends RuntimeException {

    /** Creates a parse exception with a descriptive message. */
    public OasParseException(String message) {
        super(message);
    }

    /** Creates a parse exception with a descriptive message and underlying cause. */
    public OasParseException(String message, Throwable cause) {
        super(message, cause);
    }
}
