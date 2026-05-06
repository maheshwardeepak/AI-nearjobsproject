package com.nearjobs.application.service;

import com.nearjobs.application.domain.Application;
import com.nearjobs.application.domain.ApplicationStatus;
import com.nearjobs.application.dto.ApplicationRequest;
import com.nearjobs.application.dto.ApplicationResponse;
import com.nearjobs.application.dto.ApplicationStatusUpdate;
import com.nearjobs.application.repository.ApplicationRepository;
import com.nearjobs.common.exception.ConflictException;
import com.nearjobs.common.exception.ForbiddenException;
import com.nearjobs.common.exception.NotFoundException;
import com.nearjobs.common.security.CurrentUser;
import com.nearjobs.job.domain.Job;
import com.nearjobs.job.domain.JobStatus;
import com.nearjobs.job.repository.JobRepository;
import com.nearjobs.notification.domain.NotificationType;
import com.nearjobs.notification.service.NotificationService;
import com.nearjobs.notification.service.NotificationService.NotificationDraft;
import com.nearjobs.user.domain.EmployerProfile;
import com.nearjobs.user.domain.JobseekerProfile;
import com.nearjobs.user.domain.UserRole;
import com.nearjobs.user.service.EmployerProfileService;
import com.nearjobs.user.service.JobseekerProfileService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Application lifecycle service.
 *
 * <p>Rules enforced here:
 * <ul>
 *   <li><strong>Duplicate-apply block</strong> — the unique
 *       {@code (job_id, jobseeker_id)} constraint is the source of truth at
 *       the database level; we check first to return a friendly 409 before
 *       letting Postgres throw a generic constraint violation.</li>
 *   <li><strong>Job must be ACTIVE</strong> — applying to DRAFT/PENDING/PAUSED/
 *       CLOSED/REJECTED jobs returns 409.</li>
 *   <li><strong>State machine</strong> — {@link ApplicationStatus#canTransitionTo}
 *       is the canonical guard. Jobseekers can only WITHDRAW; employers can
 *       move an application along the funnel.</li>
 *   <li><strong>Ownership</strong> — only the applicant can withdraw; only
 *       the job's employer can update status / set notes.</li>
 *   <li><strong>Notifications</strong> — fanned out asynchronously on every
 *       persisted state change.</li>
 * </ul>
 */
@Service
public class ApplicationService {

    private static final Logger LOG = LoggerFactory.getLogger(ApplicationService.class);

    private final ApplicationRepository applications;
    private final JobRepository jobs;
    private final JobseekerProfileService jobseekers;
    private final EmployerProfileService employers;
    private final CurrentUser currentUser;
    private final NotificationService notifications;

    public ApplicationService(final ApplicationRepository applications,
                              final JobRepository jobs,
                              final JobseekerProfileService jobseekers,
                              final EmployerProfileService employers,
                              final CurrentUser currentUser,
                              final NotificationService notifications) {
        this.applications = applications;
        this.jobs = jobs;
        this.jobseekers = jobseekers;
        this.employers = employers;
        this.currentUser = currentUser;
        this.notifications = notifications;
    }

    // ====================================================================
    // Apply / withdraw (jobseeker)
    // ====================================================================
    @Transactional
    public ApplicationResponse apply(final UUID jobId, final ApplicationRequest req) {
        final UUID userId = currentUser.requireId();
        if (currentUser.require().role() != UserRole.JOBSEEKER) {
            throw new ForbiddenException("Only jobseekers can apply for jobs");
        }
        final JobseekerProfile profile = jobseekers.loadOwnedBy(userId);
        final Job job = jobs.findById(jobId)
                .orElseThrow(() -> new NotFoundException("Job not found"));

        if (job.getStatus() != JobStatus.ACTIVE) {
            throw new ConflictException("Job is not accepting applications (status=" + job.getStatus() + ")");
        }
        if (applications.existsByJobIdAndJobseekerId(jobId, profile.getId())) {
            throw new ConflictException("You have already applied to this job");
        }

        final Application a = new Application();
        a.setJob(job);
        a.setJobseeker(profile);
        a.setCoverLetter(blankToNull(req.coverLetter()));
        a.setResumeUrl(req.resumeUrl() != null ? req.resumeUrl() : profile.getResumeUrl());
        a.setExpectedSalary(req.expectedSalary());
        a.setStatus(ApplicationStatus.SUBMITTED);
        // Seed status history with the initial state
        final Map<String, Object> seed = new HashMap<>();
        seed.put("from", null);
        seed.put("to",   ApplicationStatus.SUBMITTED.name());
        seed.put("at",   java.time.OffsetDateTime.now().toString());
        seed.put("by",   userId.toString());
        a.getStatusHistory().add(seed);

        final Application saved = applications.save(a);
        LOG.info("Application created id={} job={} seeker={}", saved.getId(), jobId, profile.getId());

        // Notify the employer (their inbox)
        if (job.getEmployer() != null && job.getEmployer().getUser() != null) {
            notifications.publish(new NotificationDraft(
                    job.getEmployer().getUser().getId(),
                    NotificationType.APPLICATION_RECEIVED,
                    "New application: " + job.getTitle(),
                    profile.getUser() != null && profile.getUser().getFullName() != null
                            ? profile.getUser().getFullName() + " applied to " + job.getTitle()
                            : "A jobseeker applied to " + job.getTitle(),
                    Map.of("jobId", job.getId().toString(),
                           "applicationId", saved.getId().toString())));
        }
        return ApplicationResponse.from(saved);
    }

    @Transactional
    public ApplicationResponse withdraw(final UUID applicationId) {
        final UUID userId = currentUser.requireId();
        final Application a = applications.findById(applicationId)
                .orElseThrow(() -> new NotFoundException("Application not found"));
        // Only the applicant may withdraw.
        if (a.getJobseeker() == null || a.getJobseeker().getUser() == null
                || !a.getJobseeker().getUser().getId().equals(userId)) {
            throw new ForbiddenException("Only the applicant can withdraw");
        }
        if (a.getStatus().isTerminal()) {
            throw new ConflictException("Application is already terminal (status=" + a.getStatus() + ")");
        }
        a.transitionTo(ApplicationStatus.WITHDRAWN, userId);
        final Application saved = applications.save(a);
        notifyEmployerOfStatus(saved);
        return ApplicationResponse.from(saved);
    }

    // ====================================================================
    // Status updates (employer)
    // ====================================================================
    @Transactional
    public ApplicationResponse updateStatus(final UUID applicationId, final ApplicationStatusUpdate req) {
        final UUID userId = currentUser.requireId();
        if (currentUser.require().role() != UserRole.EMPLOYER) {
            throw new ForbiddenException("Only employers can update application status");
        }
        final EmployerProfile employer = employers.loadOwnedBy(userId);

        final Application a = applications.findById(applicationId)
                .orElseThrow(() -> new NotFoundException("Application not found"));
        if (a.getJob() == null || a.getJob().getEmployer() == null
                || !a.getJob().getEmployer().getId().equals(employer.getId())) {
            throw new ForbiddenException("Application does not belong to your jobs");
        }
        if (req.status() == ApplicationStatus.WITHDRAWN) {
            throw new ConflictException("Employers cannot withdraw applications; only the applicant can");
        }
        if (!a.getStatus().canTransitionTo(req.status())) {
            throw new ConflictException(
                    "Illegal application transition: " + a.getStatus() + " -> " + req.status());
        }
        a.transitionTo(req.status(), userId);
        if (req.notes() != null) a.setEmployerNotes(req.notes().trim());
        final Application saved = applications.save(a);

        notifyJobseekerOfStatus(saved);
        return ApplicationResponse.from(saved);
    }

    // ====================================================================
    // Reads
    // ====================================================================
    @Transactional(readOnly = true)
    public Page<ApplicationResponse> mine(final ApplicationStatus statusFilter,
                                          final int page, final int size) {
        final UUID userId = currentUser.requireId();
        if (currentUser.require().role() != UserRole.JOBSEEKER) {
            throw new ForbiddenException("Only jobseekers can list their own applications");
        }
        final JobseekerProfile p = jobseekers.loadOwnedBy(userId);
        final Pageable pageable = pageable(page, size);
        final Page<Application> result = (statusFilter == null)
                ? applications.findByJobseekerId(p.getId(), pageable)
                : applications.findByJobseekerIdAndStatus(p.getId(), statusFilter, pageable);
        return result.map(ApplicationResponse::from);
    }

    @Transactional(readOnly = true)
    public Page<ApplicationResponse> byJob(final UUID jobId, final ApplicationStatus statusFilter,
                                           final int page, final int size) {
        final UUID userId = currentUser.requireId();
        if (currentUser.require().role() != UserRole.EMPLOYER) {
            throw new ForbiddenException("Only employers can list applications for a job");
        }
        final EmployerProfile employer = employers.loadOwnedBy(userId);
        final Job job = jobs.findById(jobId)
                .orElseThrow(() -> new NotFoundException("Job not found"));
        if (job.getEmployer() == null || !job.getEmployer().getId().equals(employer.getId())) {
            throw new ForbiddenException("Job does not belong to your account");
        }
        final Pageable pageable = pageable(page, size);
        final Page<Application> result = (statusFilter == null)
                ? applications.findByJobId(jobId, pageable)
                : applications.findByJobIdAndStatus(jobId, statusFilter, pageable);
        return result.map(ApplicationResponse::from);
    }

    @Transactional(readOnly = true)
    public Page<ApplicationResponse> forEmployer(final int page, final int size) {
        final UUID userId = currentUser.requireId();
        if (currentUser.require().role() != UserRole.EMPLOYER) {
            throw new ForbiddenException("Only employers can list received applications");
        }
        final EmployerProfile employer = employers.loadOwnedBy(userId);
        final Pageable pageable = pageable(page, size);
        return applications.findByJob_Employer_Id(employer.getId(), pageable)
                .map(ApplicationResponse::from);
    }

    @Transactional
    public ApplicationResponse byId(final UUID applicationId) {
        final UUID userId = currentUser.requireId();
        final UserRole role = currentUser.require().role();
        final Application a = applications.findById(applicationId)
                .orElseThrow(() -> new NotFoundException("Application not found"));

        switch (role) {
            case JOBSEEKER -> {
                if (a.getJobseeker() == null || a.getJobseeker().getUser() == null
                        || !a.getJobseeker().getUser().getId().equals(userId)) {
                    throw new ForbiddenException("Application does not belong to you");
                }
            }
            case EMPLOYER -> {
                final EmployerProfile employer = employers.loadOwnedBy(userId);
                if (a.getJob() == null || a.getJob().getEmployer() == null
                        || !a.getJob().getEmployer().getId().equals(employer.getId())) {
                    throw new ForbiddenException("Application does not belong to your jobs");
                }
                // Employer side-effect: viewing flips SUBMITTED -> VIEWED automatically.
                if (a.getStatus() == ApplicationStatus.SUBMITTED) {
                    a.transitionTo(ApplicationStatus.VIEWED, userId);
                    applications.save(a);
                    notifyJobseekerOfStatus(a);
                }
            }
            case ADMIN -> { /* Admins may see anything */ }
        }
        return ApplicationResponse.from(a);
    }

    // ====================================================================
    // Helpers
    // ====================================================================
    private void notifyJobseekerOfStatus(final Application a) {
        if (a.getJobseeker() == null || a.getJobseeker().getUser() == null) return;
        notifications.publish(new NotificationDraft(
                a.getJobseeker().getUser().getId(),
                NotificationType.APPLICATION_STATUS_CHANGED,
                "Application update: " + a.getStatus().name(),
                "Your application for \"" + (a.getJob() == null ? "" : a.getJob().getTitle())
                        + "\" is now " + a.getStatus().name(),
                Map.of("applicationId", a.getId().toString(),
                       "status",        a.getStatus().name(),
                       "jobId",         a.getJob() == null ? "" : a.getJob().getId().toString())));
    }

    private void notifyEmployerOfStatus(final Application a) {
        if (a.getJob() == null || a.getJob().getEmployer() == null
                || a.getJob().getEmployer().getUser() == null) return;
        notifications.publish(new NotificationDraft(
                a.getJob().getEmployer().getUser().getId(),
                NotificationType.APPLICATION_STATUS_CHANGED,
                "Applicant withdrew",
                "An applicant withdrew their application for \"" + a.getJob().getTitle() + "\"",
                Map.of("applicationId", a.getId().toString(),
                       "status",        a.getStatus().name())));
    }

    private static Pageable pageable(final int page, final int size) {
        return PageRequest.of(Math.max(0, page), Math.min(Math.max(1, size), 100),
                Sort.by(Sort.Direction.DESC, "appliedAt"));
    }

    private static String blankToNull(final String s) {
        if (s == null) return null;
        final String t = s.trim();
        return t.isEmpty() ? null : t;
    }
}
