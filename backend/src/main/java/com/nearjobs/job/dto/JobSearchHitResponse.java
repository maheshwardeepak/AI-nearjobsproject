package com.nearjobs.job.dto;

import com.nearjobs.job.repository.dto.JobSearchHit;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.UUID;

/** Public-facing search-result DTO; thin wrapper over the projection record. */
public record JobSearchHitResponse(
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
) {
    public static JobSearchHitResponse from(final JobSearchHit h) {
        return new JobSearchHitResponse(
                h.id(), h.slug(), h.title(), h.city(),
                h.jobType(), h.workMode(),
                h.salaryMin(), h.salaryMax(), h.currency(),
                h.employerId(), h.companyName(),
                h.distanceMeters(), h.relevanceScore(), h.publishedAt()
        );
    }
}
