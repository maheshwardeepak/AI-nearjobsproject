package com.nearjobs.common.exception;

import org.springframework.http.HttpStatus;

/** Thrown when a request collides with current state (e.g. duplicate apply). Maps to HTTP 409. */
public class ConflictException extends ApiException {
    public ConflictException(final String message) {
        super(HttpStatus.CONFLICT, "conflict", message);
    }
}
