package com.nearjobs.common.exception;

import org.springframework.http.HttpStatus;

/**
 * Base class for all NearJobs domain exceptions translated by
 * {@link GlobalExceptionHandler} into RFC-7807 problem+json responses.
 */
public class ApiException extends RuntimeException {

    private final HttpStatus status;
    private final String code;

    public ApiException(final HttpStatus status, final String code, final String message) {
        super(message);
        this.status = status;
        this.code = code;
    }

    public ApiException(final HttpStatus status, final String code, final String message, final Throwable cause) {
        super(message, cause);
        this.status = status;
        this.code = code;
    }

    public HttpStatus getStatus() { return status; }
    public String getCode()       { return code; }
}
