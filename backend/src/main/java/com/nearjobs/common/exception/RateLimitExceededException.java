package com.nearjobs.common.exception;

import org.springframework.http.HttpStatus;

/** Thrown when a request exceeds bucket4j-defined rate limits. Maps to HTTP 429. */
public class RateLimitExceededException extends ApiException {
    public RateLimitExceededException(final String message) {
        super(HttpStatus.TOO_MANY_REQUESTS, "rate_limit_exceeded", message);
    }
}
