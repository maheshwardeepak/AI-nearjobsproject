package com.nearjobs.job.repository.dto;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.UUID;

/**
 * Compact projection returned by the native geo+text search query. We
 * deliberately do not return the full {@link com.nearjobs.job.domain.Job}
 * because (a) the search endpoint should not eagerly load the employer graph
 * and (b) we expose computed columns ({@code distanceMeters}, {@code rank})
 * that aren't part of the entity.
 */
public record JobSearchHit(
        UUID            id,
        String          slug,
        String          title,
        String          city,
        String          jobType,
        String          workMode,
        BigDecimal      salaryMin,
        BigDecimal      salaryMax,
        String          currency,
        UUID            employerId,
        String          companyName,
        Double          distanceMeters,
        Double          relevanceScore,
        OffsetDateTime  publishedAt
) {}
