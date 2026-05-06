package com.nearjobs.job.dto;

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
        OffsetDateTime  createdAt
) {
    public static JobResponse from(final Job j) {
        return new JobResponse(
                j.getId(),
                j.getEmployer() == null ? null : j.getEmployer().getId(),
                j.getEmployer() == null ? null : j.getEmployer().getCompanyName(),
                j.getTitle(),
                j.getSlug(),
                j.getDescription(),
                j.getResponsibilities(),
                j.getRequirements(),
                List.copyOf(j.getSkillsRequired()),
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
                j.getCreatedAt()
        );
    }
}
