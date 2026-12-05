package com.codeatlas.common;

/**
 * Signals a missing resource; carries an API error code used in the error envelope.
 */
public class ResourceNotFoundException extends RuntimeException {

    private final String code;

    public ResourceNotFoundException(String code, String message) {
        super(message);
        this.code = code;
    }

    public String getCode() {
        return code;
    }
}
