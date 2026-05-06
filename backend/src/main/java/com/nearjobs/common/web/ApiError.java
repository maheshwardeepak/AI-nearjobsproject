package com.nearjobs.common.web;

import com.fasterxml.jackson.annotation.JsonInclude;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;

/**
 * Plain DTO mirroring the RFC-7807 problem+json shape produced by
 * {@link com.nearjobs.common.exception.GlobalExceptionHandler}. Used by tests
 * and clients that prefer to deserialize errors into a typed object instead
 * of relying on Spring's {@code ProblemDetail}.
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record ApiError(
        String                code,
        String                title,
        String                detail,
        int                   status,
        String                instance,
        OffsetDateTime        timestamp,
        List<Map<String, String>> errors
) {}
