package com.nearjobs.application.dto;

import com.nearjobs.application.domain.Application;
import com.nearjobs.application.domain.ApplicationStatus;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public record ApplicationResponse(
        UUID                          id,
        UUID                          jobId,
        String                        jobTitle,
        UUID                          jobseekerId,
        String                        coverLetter,
        String                        resumeUrl,
        BigDecimal                    expectedSalary,
        ApplicationStatus             status,
        List<Map<String, Object>>     statusHistory,
        String                        employerNotes,
        OffsetDateTime                appliedAt,
        OffsetDateTime                updatedAt
) {
    public static ApplicationResponse from(final Application a) {
        return new ApplicationResponse(
                a.getId(),
                a.getJob() == null ? null : a.getJob().getId(),
                a.getJob() == null ? null : a.getJob().getTitle(),
                a.getJobseeker() == null ? null : a.getJobseeker().getId(),
                a.getCoverLetter(),
                a.getResumeUrl(),
                a.getExpectedSalary(),
                a.getStatus(),
                a.getStatusHistory() == null ? List.of() : List.copyOf(a.getStatusHistory()),
                a.getEmployerNotes(),
                a.getAppliedAt(),
                a.getUpdatedAt()
        );
    }
}
