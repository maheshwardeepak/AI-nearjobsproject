package com.nearjobs.job.service;

import com.nearjobs.common.exception.BadRequestException;
import com.nearjobs.common.geo.GeoPoint;
import com.nearjobs.job.domain.JobType;
import com.nearjobs.job.domain.SalaryPeriod;
import com.nearjobs.job.domain.WorkMode;
import com.nearjobs.job.dto.JobRequest;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class JobValidatorTest {

    private final JobValidator validator = new JobValidator();

    private static JobRequest valid() {
        return new JobRequest(
                "Senior Engineer",
                "Build production systems",
                null, null, List.of("java"),
                JobType.FULL_TIME, WorkMode.ONSITE,
                2, 8,
                BigDecimal.valueOf(50_000), BigDecimal.valueOf(80_000),
                SalaryPeriod.MONTHLY, "INR",
                new GeoPoint(19.076, 72.8777),
                null, "Mumbai", null, null, null,
                1, OffsetDateTime.now().plusDays(15));
    }

    @Test
    void acceptsValidRequest() {
        assertThatCode(() -> validator.validate(valid())).doesNotThrowAnyException();
    }

    @Test
    void rejectsInvertedExperience() {
        final JobRequest req = new JobRequest(
                "T", "D", null, null, null,
                JobType.FULL_TIME, WorkMode.ONSITE,
                10, 2, null, null, SalaryPeriod.MONTHLY, "INR",
                new GeoPoint(0.0,0.0), null,null,null,null,null, 1, null);
        assertThatThrownBy(() -> validator.validate(req))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("experienceMax");
    }

    @Test
    void rejectsInvertedSalary() {
        final JobRequest req = new JobRequest(
                "T", "D", null, null, null,
                JobType.FULL_TIME, WorkMode.ONSITE,
                0, 5,
                BigDecimal.valueOf(80_000), BigDecimal.valueOf(50_000),
                SalaryPeriod.MONTHLY, "INR",
                new GeoPoint(0.0,0.0), null,null,null,null,null, 1, null);
        assertThatThrownBy(() -> validator.validate(req))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("salaryMax");
    }

    @Test
    void rejectsMissingLocation() {
        final JobRequest req = new JobRequest(
                "T", "D", null, null, null,
                JobType.FULL_TIME, WorkMode.ONSITE,
                0, 5, null, null, SalaryPeriod.MONTHLY, "INR",
                null, null,null,null,null,null, 1, null);
        assertThatThrownBy(() -> validator.validate(req))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("location");
    }

    @Test
    void rejectsPastExpiry() {
        final JobRequest req = new JobRequest(
                "T", "D", null, null, null,
                JobType.FULL_TIME, WorkMode.ONSITE,
                0, 5, null, null, SalaryPeriod.MONTHLY, "INR",
                new GeoPoint(0.0,0.0), null,null,null,null,null,
                1, OffsetDateTime.now().minusDays(1));
        assertThatThrownBy(() -> validator.validate(req))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("expiresAt");
    }
}
