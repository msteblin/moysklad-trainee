package io.github.msteblin.Marketplace.exception;

import java.util.List;

public record ErrorResponse(
        int status,
        String error,
        String explanation,
        List<FieldError> fieldErrors
) {
    public ErrorResponse(int status, String error, String message) {
        this(status, error, message, List.of());
    }
}
