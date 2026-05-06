package com.nearjobs.common.web;

import com.fasterxml.jackson.annotation.JsonInclude;

import java.time.OffsetDateTime;

/**
 * Lightweight, optional success envelope. Used by endpoints whose response
 * benefits from a uniform shape (status, data, message, timestamp). Endpoints
 * that already return a domain DTO with a clearly-shaped contract should
 * return that DTO directly — wrapping every response is unnecessary noise.
 *
 * <p>Errors are produced as RFC-7807 {@link org.springframework.http.ProblemDetail}
 * by {@link com.nearjobs.common.exception.GlobalExceptionHandler} and never
 * use this envelope.
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record ApiResponse<T>(
        boolean         success,
        T               data,
        String          message,
        OffsetDateTime  timestamp
) {

    public static <T> ApiResponse<T> ok(final T data) {
        return new ApiResponse<>(true, data, null, OffsetDateTime.now());
    }

    public static <T> ApiResponse<T> ok(final T data, final String message) {
        return new ApiResponse<>(true, data, message, OffsetDateTime.now());
    }

    public static ApiResponse<Void> message(final String message) {
        return new ApiResponse<>(true, null, message, OffsetDateTime.now());
    }
}
