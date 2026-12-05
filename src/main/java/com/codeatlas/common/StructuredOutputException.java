package com.codeatlas.common;

/**
 * Signals that the model produced text that could not be mapped to the requested
 * structured output type after all retries.
 */
public class StructuredOutputException extends RuntimeException {

    public StructuredOutputException(String message, Throwable cause) {
        super(message, cause);
    }
}
