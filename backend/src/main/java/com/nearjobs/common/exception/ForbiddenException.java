package com.nearjobs.common.exception;

import org.springframework.http.HttpStatus;

/** Thrown when the authenticated principal lacks rights for an operation. Maps to HTTP 403. */
public class ForbiddenException extends ApiException {
    public ForbiddenException(final String message) {
        super(HttpStatus.FORBIDDEN, "forbidden", message);
    }
}
