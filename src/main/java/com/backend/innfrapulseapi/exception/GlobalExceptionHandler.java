package com.backend.innfrapulseapi.exception;

import com.backend.innfrapulseapi.base.PayloadApi;
import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import java.util.HashMap;
import java.util.Map;

@RestControllerAdvice
@Slf4j
public class GlobalExceptionHandler {

    @ExceptionHandler(ProblemDetailException.class)
    public ResponseEntity<PayloadApi<?>> handleProblemDetail(ProblemDetailException ex, HttpServletRequest request) {
        log.warn("ProblemDetailException [{}]: {} at {}", ex.getErrorCode(), ex.getDetail(), request.getRequestURI());
        PayloadApi<?> response = PayloadApi.builder()
                .success(false)
                .code(ex.getStatus().value())
                .message(ex.getDetail())
                .error(ex.getErrorCode())
                .payload(ex.getProperties())
                .build();
        return ResponseEntity.status(ex.getStatus()).body(response);
    }

    @ExceptionHandler(ResponseStatusException.class)
    public ResponseEntity<PayloadApi<?>> handleResponseStatus(ResponseStatusException ex, HttpServletRequest request) {
        log.warn("ResponseStatusException [{}]: {} at {}", ex.getStatusCode(), ex.getReason(), request.getRequestURI());
        int statusCode = ex.getStatusCode().value();
        String message = ex.getReason() != null ? ex.getReason() : ex.getStatusCode().toString();
        PayloadApi<?> response = PayloadApi.builder()
                .success(false)
                .code(statusCode)
                .message(message)
                .error(ex.getStatusCode().toString())
                .payload(null)
                .build();
        return ResponseEntity.status(ex.getStatusCode()).body(response);
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<PayloadApi<?>> handleValidation(MethodArgumentNotValidException ex, HttpServletRequest request) {
        log.warn("Validation failure at {}: {}", request.getRequestURI(), ex.getMessage());
        Map<String, String> fieldErrors = new HashMap<>();
        for (FieldError error : ex.getBindingResult().getFieldErrors()) {
            fieldErrors.put(error.getField(), error.getDefaultMessage());
        }

        PayloadApi<?> response = PayloadApi.builder()
                .success(false)
                .code(HttpStatus.BAD_REQUEST.value())
                .message("Validation failed")
                .error("VALIDATION_FAILED")
                .payload(fieldErrors)
                .build();
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(response);
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<PayloadApi<?>> handleIllegalArgument(IllegalArgumentException ex, HttpServletRequest request) {
        log.warn("IllegalArgumentException: {} at {}", ex.getMessage(), request.getRequestURI());
        PayloadApi<?> response = PayloadApi.builder()
                .success(false)
                .code(HttpStatus.BAD_REQUEST.value())
                .message(ex.getMessage())
                .error("BAD_REQUEST")
                .payload(null)
                .build();
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(response);
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<PayloadApi<?>> handleHttpMessageNotReadable(HttpMessageNotReadableException ex, HttpServletRequest request) {
        String detail = ex.getMostSpecificCause() != null ? ex.getMostSpecificCause().getMessage() : ex.getMessage();
        log.warn("HttpMessageNotReadableException at {}: {}", request.getRequestURI(), detail);
        PayloadApi<?> response = PayloadApi.builder()
                .success(false)
                .code(HttpStatus.BAD_REQUEST.value())
                .message("Invalid request payload: " + detail)
                .error("MALFORMED_REQUEST")
                .payload(null)
                .build();
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(response);
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<PayloadApi<?>> handleDataIntegrityViolation(DataIntegrityViolationException ex, HttpServletRequest request) {
        log.warn("DataIntegrityViolationException at {}: {}", request.getRequestURI(), ex.getMessage());
        PayloadApi<?> response = PayloadApi.builder()
                .success(false)
                .code(HttpStatus.BAD_REQUEST.value())
                .message("Data integrity violation: field exceeds allowed length or violates database constraints")
                .error("DATA_INTEGRITY_VIOLATION")
                .payload(null)
                .build();
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(response);
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<PayloadApi<?>> handleMethodArgumentTypeMismatch(MethodArgumentTypeMismatchException ex, HttpServletRequest request) {
        String name = ex.getName();
        String type = ex.getRequiredType() != null ? ex.getRequiredType().getSimpleName() : "unknown";
        Object value = ex.getValue();
        String message = String.format("Failed to convert value '%s' to required type '%s' for parameter '%s'", value, type, name);
        log.warn("MethodArgumentTypeMismatchException at {}: {}", request.getRequestURI(), message);
        PayloadApi<?> response = PayloadApi.builder()
                .success(false)
                .code(HttpStatus.BAD_REQUEST.value())
                .message(message)
                .error("INVALID_PARAMETER_TYPE")
                .payload(null)
                .build();
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(response);
    }

    @ExceptionHandler(NoResourceFoundException.class)
    public ResponseEntity<PayloadApi<?>> handleNoResourceFound(NoResourceFoundException ex, HttpServletRequest request) {
        log.warn("Resource not found: {}", request.getRequestURI());
        PayloadApi<?> response = PayloadApi.builder()
                .success(false)
                .code(HttpStatus.NOT_FOUND.value())
                .message("Resource not found")
                .error("NOT_FOUND")
                .payload(null)
                .build();
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(response);
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<PayloadApi<?>> handleGenericException(Exception ex, HttpServletRequest request) {
        log.error("Unhandled exception at {}: ", request.getRequestURI(), ex);
        PayloadApi<?> response = PayloadApi.builder()
                .success(false)
                .code(HttpStatus.INTERNAL_SERVER_ERROR.value())
                .message("Internal server error")
                .error("INTERNAL_SERVER_ERROR")
                .payload(null)
                .build();
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
    }
}
