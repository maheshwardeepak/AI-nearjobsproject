package com.nearjobs.common.exception;

import org.springframework.http.HttpStatus;

/** Thrown when a requested resource cannot be located. Maps to HTTP 404. */
public class NotFoundException extends ApiException {
    public NotFoundException(final String message) {
        super(HttpStatus.NOT_FOUND, "not_found", message);
    }
}
