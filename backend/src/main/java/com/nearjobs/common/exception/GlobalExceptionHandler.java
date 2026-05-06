package com.nearjobs.common.exception;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.ConstraintViolationException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.NoHandlerFoundException;

import java.net.URI;
import java.time.OffsetDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Centralised RFC-7807 (problem+json) error rendering. Every exception thrown
 * by a controller flows through here so we never leak stack traces or
 * inconsistent error shapes to clients.
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger LOG = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler(ApiException.class)
    public ResponseEntity<ProblemDetail> handleApi(final ApiException ex, final HttpServletRequest req) {
        return build(ex.getStatus(), ex.getCode(), ex.getMessage(), req, null);
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ProblemDetail> handleValidation(final MethodArgumentNotValidException ex,
                                                          final HttpServletRequest req) {
        final Map<String, Object> details = new LinkedHashMap<>();
        final List<Map<String, String>> fieldErrors = ex.getBindingResult().getFieldErrors().stream()
                .map(this::fieldErrorToMap)
                .toList();
        details.put("errors", fieldErrors);
        return build(HttpStatus.BAD_REQUEST, "validation_failed", "Request validation failed.", req, details);
    }

    @ExceptionHandler(ConstraintViolationException.class)
    public ResponseEntity<ProblemDetail> handleConstraint(final ConstraintViolationException ex,
                                                          final HttpServletRequest req) {
        final Map<String, Object> details = Map.of("violations",
                ex.getConstraintViolations().stream()
                        .map(v -> Map.of("path", v.getPropertyPath().toString(), "message", v.getMessage()))
                        .toList());
        return build(HttpStatus.BAD_REQUEST, "constraint_violation", "Constraint violation.", req, details);
    }

    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<ProblemDetail> handleAccessDenied(final AccessDeniedException ex,
                                                            final HttpServletRequest req) {
        return build(HttpStatus.FORBIDDEN, "access_denied", "Access is denied.", req, null);
    }

    @ExceptionHandler(AuthenticationException.class)
    public ResponseEntity<ProblemDetail> handleAuth(final AuthenticationException ex, final HttpServletRequest req) {
        return build(HttpStatus.UNAUTHORIZED, "unauthorized", "Authentication required.", req, null);
    }

    @ExceptionHandler(NoHandlerFoundException.class)
    public ResponseEntity<ProblemDetail> handleNoHandler(final NoHandlerFoundException ex,
                                                         final HttpServletRequest req) {
        return build(HttpStatus.NOT_FOUND, "not_found", "Resource not found.", req, null);
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ProblemDetail> handleTypeMismatch(final MethodArgumentTypeMismatchException ex,
                                                            final HttpServletRequest req) {
        final String msg = String.format("Parameter '%s' has invalid value '%s'",
                ex.getName(), String.valueOf(ex.getValue()));
        return build(HttpStatus.BAD_REQUEST, "type_mismatch", msg, req, null);
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<ProblemDetail> handleDataIntegrity(final DataIntegrityViolationException ex,
                                                             final HttpServletRequest req) {
        LOG.warn("Data integrity violation", ex);
        return build(HttpStatus.CONFLICT, "data_integrity",
                "The request conflicts with current data state.", req, null);
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ProblemDetail> handleAny(final Exception ex, final HttpServletRequest req) {
        LOG.error("Unhandled exception", ex);
        return build(HttpStatus.INTERNAL_SERVER_ERROR, "internal_error",
                "An unexpected error occurred.", req, null);
    }

    // ---- helpers ----
    private ResponseEntity<ProblemDetail> build(final HttpStatus status,
                                                final String code,
                                                final String detail,
                                                final HttpServletRequest req,
                                                final Map<String, Object> extras) {
        final ProblemDetail problem = ProblemDetail.forStatusAndDetail(status, detail);
        problem.setType(URI.create("https://nearjobs.local/errors/" + code));
        problem.setTitle(status.getReasonPhrase());
        problem.setInstance(URI.create(req.getRequestURI()));
        problem.setProperty("code", code);
        problem.setProperty("timestamp", OffsetDateTime.now().toString());
        if (extras != null) {
            extras.forEach(problem::setProperty);
        }
        return ResponseEntity.status(status).body(problem);
    }

    private Map<String, String> fieldErrorToMap(final FieldError fe) {
        return Map.of(
                "field",   fe.getField(),
                "message", fe.getDefaultMessage() == null ? "invalid" : fe.getDefaultMessage(),
                "code",    fe.getCode() == null ? "invalid" : fe.getCode());
    }
}
