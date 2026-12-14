package io.github.msteblin.Marketplace.exception;

import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import java.io.PrintWriter;
import java.io.StringWriter;
import java.util.List;

@RestControllerAdvice
@SuppressWarnings("unused")
@Slf4j
public class ExceptionHandler {
    @org.springframework.web.bind.annotation.ExceptionHandler(NotFoundException.class)
    @ResponseStatus(HttpStatus.NOT_FOUND)
    public ErrorResponse handleNotFoundException(NotFoundException exception) {
        printStackTrace(exception);
        log.debug("Not found: {}", exception.getMessage(), exception);
        return new ErrorResponse(
                HttpStatus.NOT_FOUND.value(),
                "Not found",
                exception.getMessage()
        );
    }

    @org.springframework.web.bind.annotation.ExceptionHandler(BadRequestException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public ErrorResponse handleBadRequestException(BadRequestException exception) {
        printStackTrace(exception);
        log.debug("Bad request: {}", exception.getMessage(), exception);
        return new ErrorResponse(
                HttpStatus.BAD_REQUEST.value(),
                "Bad request",
                exception.getMessage()
        );
    }

    @org.springframework.web.bind.annotation.ExceptionHandler(MethodArgumentNotValidException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public ErrorResponse handleValidationException(MethodArgumentNotValidException exception) {
        printStackTrace(exception);
        log.debug("Validation failed: {}", exception.getMessage(), exception);
        List<FieldError> fieldErrors = exception.getBindingResult()
                .getFieldErrors()
                .stream()
                .map(err -> new FieldError(err.getField(), err.getDefaultMessage()))
                .toList();
        return new ErrorResponse(
                HttpStatus.BAD_REQUEST.value(),
                "Bad request",
                "Invalid request body",
                fieldErrors
        );
    }

    @org.springframework.web.bind.annotation.ExceptionHandler(HttpMessageNotReadableException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public ErrorResponse handleUnreadableMessage(HttpMessageNotReadableException exception) {
        printStackTrace(exception);
        log.debug("Unreadable message: {}", exception.getMessage(), exception);
        return new ErrorResponse(
                HttpStatus.BAD_REQUEST.value(),
                "Invalid JSON",
                exception.getMessage()
        );
    }

    @org.springframework.web.bind.annotation.ExceptionHandler(MethodArgumentTypeMismatchException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public ErrorResponse handleTypeMismatch(MethodArgumentTypeMismatchException exception) {
        printStackTrace(exception);
        log.debug("Type mismatch: {}", exception.getMessage(), exception);
        String expectedType = exception.getRequiredType() != null
                ? exception.getRequiredType().getSimpleName()
                : "valid value";
        return new ErrorResponse(
                HttpStatus.BAD_REQUEST.value(),
                "Invalid parameter",
                "Parameter '%s' must be a valid %s".formatted(exception.getName(), expectedType)
        );
    }

    @org.springframework.web.bind.annotation.ExceptionHandler(IdempotencyException.class)
    @ResponseStatus(HttpStatus.CONFLICT)
    public ErrorResponse handleIdempotencyException(IdempotencyException exception) {
        printStackTrace(exception);
        log.debug("Idempotency error: {}", exception.getMessage(), exception);
        return new ErrorResponse(
                HttpStatus.CONFLICT.value(),
                "Idempotency error",
                exception.getMessage()
        );
    }

    @org.springframework.web.bind.annotation.ExceptionHandler(DataIntegrityViolationException.class)
    @ResponseStatus(HttpStatus.CONFLICT)
    public ErrorResponse handleDataIntegrityViolation(DataIntegrityViolationException exception) {
        printStackTrace(exception);
        log.warn("Data integrity violation", exception);
        return new ErrorResponse(
                HttpStatus.CONFLICT.value(),
                "Data integrity violation",
                exception.getMessage()
        );
    }

    @org.springframework.web.bind.annotation.ExceptionHandler(Exception.class)
    @ResponseStatus(HttpStatus.INTERNAL_SERVER_ERROR)
    public ErrorResponse handleUnexpectedException(Exception exception) {
        printStackTrace(exception);
        log.error("Unhandled exception", exception);
        return new ErrorResponse(
                HttpStatus.INTERNAL_SERVER_ERROR.value(),
                "Internal server error",
                "Unexpected error"
        );
    }

    private void printStackTrace(Exception e) {
        StringWriter s = new StringWriter();
        e.printStackTrace(new PrintWriter(s));
        log.trace("Stack trace: {}", s);
    }
}
