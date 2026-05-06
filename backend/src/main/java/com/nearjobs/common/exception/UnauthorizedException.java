package com.nearjobs.common.exception;

import org.springframework.http.HttpStatus;

/** Thrown when a request lacks valid authentication. Maps to HTTP 401. */
public class UnauthorizedException extends ApiException {
    public UnauthorizedException(final String message) {
        super(HttpStatus.UNAUTHORIZED, "unauthorized", message);
    }
}
