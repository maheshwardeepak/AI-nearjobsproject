package com.nearjobs.common.exception;

import org.springframework.http.HttpStatus;

/** Thrown for client-side input errors that aren't covered by bean validation. Maps to HTTP 400. */
public class BadRequestException extends ApiException {
    public BadRequestException(final String message) {
        super(HttpStatus.BAD_REQUEST, "bad_request", message);
    }
}
