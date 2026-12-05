package com.codeatlas.common;

import java.time.Instant;

/**
 * Consistent error envelope: {@code {"error": {"code", "message"}, "timestamp"}}.
 */
public record ErrorResponse(ErrorDetail error, Instant timestamp) {

    public record ErrorDetail(String code, String message) {
    }

    public static ErrorResponse of(String code, String message) {
        return new ErrorResponse(new ErrorDetail(code, message), Instant.now());
    }
}
