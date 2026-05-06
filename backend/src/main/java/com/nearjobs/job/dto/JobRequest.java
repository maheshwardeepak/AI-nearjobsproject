package com.nearjobs.job.dto;

import com.nearjobs.common.geo.GeoPoint;
import com.nearjobs.job.domain.JobType;
import com.nearjobs.job.domain.SalaryPeriod;
import com.nearjobs.job.domain.WorkMode;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;

public record JobRequest(
        @NotBlank @Size(max = 200)              String title,
        @NotBlank @Size(max = 20_000)           String description,
        @Size(max = 10_000)                     String responsibilities,
        @Size(max = 10_000)                     String requirements,
        @Size(max = 30) List<@Size(max = 80) String> skillsRequired,
        @NotNull                                JobType jobType,
        @NotNull                                WorkMode workMode,
        @Min(0) @Max(50)                        Integer experienceMin,
        @Min(0) @Max(50)                        Integer experienceMax,
        @DecimalMin("0")                        BigDecimal salaryMin,
        @DecimalMin("0")                        BigDecimal salaryMax,
        @NotNull                                SalaryPeriod salaryPeriod,
        @Size(min = 3, max = 3)                 String currency,
        @NotNull @Valid                         GeoPoint location,
        @Size(max = 500)                        String address,
        @Size(max = 120)                        String city,
        @Size(max = 120)                        String state,
        @Size(max = 120)                        String country,
        @Size(max = 20)                         String pincode,
        @Min(1)                                 Integer vacancies,
        @Future                                 OffsetDateTime expiresAt
) {}
