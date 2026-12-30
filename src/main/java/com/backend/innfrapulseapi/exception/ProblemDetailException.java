package com.backend.innfrapulseapi.exception;

import lombok.Getter;
import org.springframework.http.HttpStatus;

import java.util.Map;

@Getter
public class ProblemDetailException extends RuntimeException {

    private final HttpStatus status;
    private final String errorCode;
    private final String detail;
    private final Map<String, Object> properties;

    public ProblemDetailException(HttpStatus status, String errorCode, String detail) {
        super(detail);
        this.status = status;
        this.errorCode = errorCode;
        this.detail = detail;
        this.properties = null;
    }

    public ProblemDetailException(HttpStatus status, String errorCode, String detail, Map<String, Object> properties) {
        super(detail);
        this.status = status;
        this.errorCode = errorCode;
        this.detail = detail;
        this.properties = properties;
    }

    public static ProblemDetailException notFound(String detail) {
        return new ProblemDetailException(HttpStatus.NOT_FOUND, "NOT_FOUND", detail);
    }

    public static ProblemDetailException notFound(String errorCode, String detail) {
        return new ProblemDetailException(HttpStatus.NOT_FOUND, errorCode, detail);
    }

    public static ProblemDetailException badRequest(String detail) {
        return new ProblemDetailException(HttpStatus.BAD_REQUEST, "BAD_REQUEST", detail);
    }

    public static ProblemDetailException badRequest(String errorCode, String detail) {
        return new ProblemDetailException(HttpStatus.BAD_REQUEST, errorCode, detail);
    }

    public static ProblemDetailException unauthorized(String detail) {
        return new ProblemDetailException(HttpStatus.UNAUTHORIZED, "UNAUTHORIZED", detail);
    }

    public static ProblemDetailException forbidden(String detail) {
        return new ProblemDetailException(HttpStatus.FORBIDDEN, "FORBIDDEN", detail);
    }

    public static ProblemDetailException conflict(String errorCode, String detail) {
        return new ProblemDetailException(HttpStatus.CONFLICT, errorCode, detail);
    }

    public static ProblemDetailException tooManyRequests(String detail) {
        return new ProblemDetailException(HttpStatus.TOO_MANY_REQUESTS, "RATE_LIMIT_EXCEEDED", detail);
    }
}
