package com.nearjobs.admin.service;

import com.nearjobs.admin.dto.EmployerVerificationDecision;
import com.nearjobs.admin.dto.JobModerationDecision;
import com.nearjobs.common.audit.AuditService;
import com.nearjobs.common.exception.ConflictException;
import com.nearjobs.common.exception.NotFoundException;
import com.nearjobs.job.domain.Job;
import com.nearjobs.job.domain.JobStatus;
import com.nearjobs.job.dto.JobResponse;
import com.nearjobs.job.repository.JobRepository;
import com.nearjobs.job.service.JobService;
import com.nearjobs.notification.domain.NotificationType;
import com.nearjobs.notification.service.NotificationService;
import com.nearjobs.notification.service.NotificationService.NotificationDraft;
import com.nearjobs.user.domain.EmployerProfile;
import com.nearjobs.user.dto.EmployerProfileResponse;
import com.nearjobs.user.repository.EmployerProfileRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Admin moderation for jobs and employer verification.
 *
 * <p>Approval re-uses {@link JobService#forcePublishAsAdmin(UUID)} so the
 * 2-active-jobs cap for unverified employers is enforced even from this
 * privileged path. Rejection moves the job to {@code REJECTED} and stores
 * moderation notes on the entity for the employer to read.
 */
@Service
public class AdminJobService {

    private final JobRepository jobs;
    private final EmployerProfileRepository employers;
    private final JobService jobService;
    private final AuditService audit;
    private final NotificationService notifications;

    public AdminJobService(final JobRepository jobs,
                           final EmployerProfileRepository employers,
                           final JobService jobService,
                           final AuditService audit,
                           final NotificationService notifications) {
        this.jobs = jobs;
        this.employers = employers;
        this.jobService = jobService;
        this.audit = audit;
        this.notifications = notifications;
    }

    @Transactional(readOnly = true)
    public Page<JobResponse> list(final JobStatus statusFilter, final int page, final int size) {
        final Pageable pageable = PageRequest.of(Math.max(0, page),
                Math.min(Math.max(1, size), 100),
                Sort.by(Sort.Direction.DESC, "createdAt"));
        final Page<Job> result = (statusFilter == null)
                ? jobs.findAll(pageable)
                : jobs.findByStatus(statusFilter, pageable);
        return result.map(JobResponse::from);
    }

    @Transactional
    public JobResponse approve(final UUID jobId, final JobModerationDecision decision) {
        final Job before = jobs.findById(jobId)
                .orElseThrow(() -> new NotFoundException("Job not found"));
        if (before.getStatus() == JobStatus.ACTIVE) {
            return JobResponse.from(before);
        }
        if (before.getStatus() == JobStatus.CLOSED || before.getStatus() == JobStatus.REJECTED) {
            throw new ConflictException("Cannot approve a job in status " + before.getStatus());
        }
        if (decision != null && decision.moderationNotes() != null) {
            before.setModerationNotes(decision.moderationNotes());
            jobs.save(before);
        }
        // Re-uses the JobService method so the 2-active-jobs cap is honoured.
        final JobResponse approved = jobService.forcePublishAsAdmin(jobId);

        audit.record("admin.job.approve", "job", jobId, Map.of(
                "fromStatus", before.getStatus().name(),
                "toStatus",   "ACTIVE",
                "notes",      decision == null ? null : decision.moderationNotes()));

        notifyEmployer(before, NotificationType.JOB_APPROVED,
                "Job approved: " + before.getTitle(),
                "Your job posting has been approved and is now live.");
        return approved;
    }

    @Transactional
    public JobResponse reject(final UUID jobId, final JobModerationDecision decision) {
        final Job j = jobs.findById(jobId)
                .orElseThrow(() -> new NotFoundException("Job not found"));
        if (j.getStatus() == JobStatus.REJECTED) {
            return JobResponse.from(j);
        }
        if (j.getStatus() == JobStatus.ACTIVE || j.getStatus() == JobStatus.CLOSED) {
            throw new ConflictException("Cannot reject a job in status " + j.getStatus());
        }
        final String notes = decision == null ? null : decision.moderationNotes();
        j.markRejected(notes);
        jobs.save(j);

        audit.record("admin.job.reject", "job", jobId, Map.of(
                "notes", notes == null ? "" : notes));

        notifyEmployer(j, NotificationType.JOB_REJECTED,
                "Job rejected: " + j.getTitle(),
                notes == null
                        ? "Your job posting was rejected by a moderator."
                        : "Your job posting was rejected: " + notes);
        return JobResponse.from(j);
    }

    @Transactional
    public JobResponse forceClose(final UUID jobId, final String reason) {
        final Job j = jobs.findById(jobId)
                .orElseThrow(() -> new NotFoundException("Job not found"));
        if (j.getStatus() == JobStatus.CLOSED) return JobResponse.from(j);

        final JobStatus before = j.getStatus();
        j.setStatus(JobStatus.CLOSED);
        if (reason != null && !reason.isBlank()) j.setModerationNotes(reason);
        jobs.save(j);

        audit.record("admin.job.force_close", "job", jobId, Map.of(
                "fromStatus", before.name(),
                "reason",     reason == null ? "" : reason));

        notifyEmployer(j, NotificationType.SYSTEM,
                "Job closed by admin: " + j.getTitle(),
                reason == null ? "An administrator closed your job posting."
                               : "An administrator closed your job: " + reason);
        return JobResponse.from(j);
    }

    @Transactional
    public EmployerProfileResponse setVerification(final UUID employerProfileId,
                                                   final EmployerVerificationDecision decision) {
        final EmployerProfile e = employers.findById(employerProfileId)
                .orElseThrow(() -> new NotFoundException("Employer profile not found"));

        final boolean wasVerified = e.isVerified();
        if (wasVerified == decision.verified()) {
            return EmployerProfileResponse.from(e);
        }
        e.setVerified(decision.verified());
        employers.save(e);

        final Map<String, Object> changes = new LinkedHashMap<>();
        changes.put("verified", Map.of("from", wasVerified, "to", decision.verified()));
        if (decision.notes() != null) changes.put("notes", decision.notes());
        audit.record("admin.employer.verify", "employer_profile", employerProfileId, changes);

        if (e.getUser() != null) {
            notifications.publish(new NotificationDraft(
                    e.getUser().getId(),
                    NotificationType.ACCOUNT_VERIFIED,
                    decision.verified() ? "Employer verified" : "Employer verification revoked",
                    decision.verified()
                            ? "Your company has been verified. The 2-active-jobs limit no longer applies."
                            : "Your verified status has been revoked. Active-jobs limits apply again.",
                    Map.of("verified", decision.verified())));
        }
        return EmployerProfileResponse.from(e);
    }

    private void notifyEmployer(final Job j, final NotificationType type,
                                final String title, final String body) {
        if (j.getEmployer() != null && j.getEmployer().getUser() != null) {
            notifications.publish(new NotificationDraft(
                    j.getEmployer().getUser().getId(), type, title, body,
                    Map.of("jobId", j.getId().toString(), "status", j.getStatus().name())));
        }
    }
}
