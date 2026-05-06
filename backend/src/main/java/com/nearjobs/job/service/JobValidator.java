package com.nearjobs.job.service;

import com.nearjobs.common.exception.BadRequestException;
import com.nearjobs.job.dto.JobRequest;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

/**
 * Cross-field business validation for {@link JobRequest} payloads. Bean
 * Validation handles structural rules (sizes, formats, geo bounds); this
 * component covers semantic rules that depend on multiple fields together.
 */
@Component
public class JobValidator {

    public void validate(final JobRequest req) {
        final Integer expMin = req.experienceMin();
        final Integer expMax = req.experienceMax();
        if (expMin != null && expMax != null && expMax < expMin) {
            throw new BadRequestException("experienceMax must be >= experienceMin");
        }

        final BigDecimal lo = req.salaryMin();
        final BigDecimal hi = req.salaryMax();
        if (lo != null && hi != null && hi.compareTo(lo) < 0) {
            throw new BadRequestException("salaryMax must be >= salaryMin");
        }

        if (req.location() == null) {
            throw new BadRequestException("Job location (lat/lng) is required");
        }
        if (req.title() == null || req.title().isBlank()) {
            throw new BadRequestException("Job title is required");
        }
        if (req.description() == null || req.description().isBlank()) {
            throw new BadRequestException("Job description is required");
        }
        if (req.expiresAt() != null && !req.expiresAt().isAfter(OffsetDateTime.now())) {
            throw new BadRequestException("expiresAt must be in the future");
        }
        if (req.vacancies() != null && req.vacancies() < 1) {
            throw new BadRequestException("vacancies must be >= 1");
        }
    }
}
