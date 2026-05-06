package com.nearjobs.common.web;

import org.springframework.data.domain.Page;

import java.util.List;
import java.util.function.Function;

/**
 * Stable JSON envelope for paginated list endpoints. We deliberately do NOT
 * leak Spring's {@link Page} into the API contract because it embeds
 * implementation-specific fields and is awkward to deserialize on clients.
 */
public record PageResponse<T>(
        List<T> items,
        int     page,
        int     size,
        long    total,
        int     totalPages,
        boolean hasNext,
        boolean hasPrev
) {

    public static <S, T> PageResponse<T> from(final Page<S> page, final Function<S, T> mapper) {
        return new PageResponse<>(
                page.getContent().stream().map(mapper).toList(),
                page.getNumber(),
                page.getSize(),
                page.getTotalElements(),
                page.getTotalPages(),
                page.hasNext(),
                page.hasPrevious());
    }

    public static <T> PageResponse<T> of(final Page<T> page) {
        return from(page, Function.identity());
    }
}
