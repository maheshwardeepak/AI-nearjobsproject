package com.nearjobs.job.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.nearjobs.common.geo.GeoPoint;
import com.nearjobs.common.geo.GeoUtils;
import com.nearjobs.job.domain.Job;
import com.nearjobs.job.domain.JobStatus;
import com.nearjobs.job.domain.JobType;
import com.nearjobs.job.domain.SalaryPeriod;
import com.nearjobs.job.domain.WorkMode;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

/**
 * Full job projection. The optional {@code distanceMeters} field is filled in
 * when the caller has supplied (or has on file) a reference location, e.g.
 * the jobseeker's {@code current_location}. {@code null} when no reference
 * point is available.
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record JobResponse(
        UUID            id,
        UUID            employerId,
        String          companyName,
        String          title,
        String          slug,
        String          description,
        String          responsibilities,
        String          requirements,
        List<String>    skillsRequired,
        JobType         jobType,
        WorkMode        workMode,
        int             experienceMin,
        int             experienceMax,
        BigDecimal      salaryMin,
        BigDecimal      salaryMax,
        SalaryPeriod    salaryPeriod,
        String          currency,
        GeoPoint        location,
        String          address,
        String          city,
        String          state,
        String          country,
        String          pincode,
        int             vacancies,
        JobStatus       status,
        OffsetDateTime  expiresAt,
        long            viewCount,
        int             applicationCount,
        OffsetDateTime  publishedAt,
        OffsetDateTime  createdAt,
        Double          distanceMeters
) {

    public static JobResponse from(final Job j) {
        return from(j, null);
    }

    public static JobResponse from(final Job j, final Double distanceMeters) {
        return new JobResponse(
                j.getId(),
                j.getEmployer() == null ? null : j.getEmployer().getId(),
                j.getEmployer() == null ? null : j.getEmployer().getCompanyName(),
                j.getTitle(),
                j.getSlug(),
                j.getDescription(),
                j.getResponsibilities(),
                j.getRequirements(),
                j.getSkillsRequired() == null ? List.of() : List.copyOf(j.getSkillsRequired()),
                j.getJobType(),
                j.getWorkMode(),
                j.getExperienceMin(),
                j.getExperienceMax(),
                j.getSalaryMin(),
                j.getSalaryMax(),
                j.getSalaryPeriod(),
                j.getCurrency(),
                GeoUtils.fromPoint(j.getLocation()),
                j.getAddress(),
                j.getCity(),
                j.getState(),
                j.getCountry(),
                j.getPincode(),
                j.getVacancies(),
                j.getStatus(),
                j.getExpiresAt(),
                j.getViewCount(),
                j.getApplicationCount(),
                j.getPublishedAt(),
                j.getCreatedAt(),
                distanceMeters
        );
    }
}
