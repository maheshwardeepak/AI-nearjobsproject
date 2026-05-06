package com.nearjobs.job.service;

import com.nearjobs.common.config.AppProperties;
import com.nearjobs.common.exception.ConflictException;
import com.nearjobs.common.exception.ForbiddenException;
import com.nearjobs.common.exception.NotFoundException;
import com.nearjobs.common.geo.GeoUtils;
import com.nearjobs.common.security.CurrentUser;
import com.nearjobs.job.domain.Job;
import com.nearjobs.job.domain.JobStatus;
import com.nearjobs.job.dto.JobRequest;
import com.nearjobs.job.dto.JobResponse;
import com.nearjobs.job.repository.JobRepository;
import com.nearjobs.user.domain.EmployerProfile;
import com.nearjobs.user.domain.UserRole;
import com.nearjobs.user.service.EmployerProfileService;
import org.locationtech.jts.geom.Point;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.util.UUID;

/**
 * Job lifecycle service.
 *
 * <p>Lifecycle rules enforced here:
 * <ul>
 *   <li><strong>Two-active-jobs rule</strong> — an unverified employer may
 *       have at most {@value #UNVERIFIED_ACTIVE_LIMIT} jobs in the
 *       {@link JobStatus#ACTIVE} state simultaneously. Verified employers are
 *       unrestricted. The check fires on transitions <em>into</em>
 *       {@code ACTIVE} (publish, resume from PAUSED, admin force-publish).</li>
 *   <li><strong>Edit window</strong> — only {@code DRAFT}, {@code PENDING_REVIEW}
 *       and {@code PAUSED} jobs are mutable by their owner.</li>
 *   <li><strong>Publish gate</strong> — a verified employer publishes
 *       directly to {@code ACTIVE}; an unverified employer transitions to
 *       {@code PENDING_REVIEW}, awaiting admin approval.</li>
 *   <li><strong>Pause / close</strong> — only the owner; admins go through
 *       moderation endpoints.</li>
 *   <li><strong>Distance attachment</strong> — single-job reads attach
 *       {@code distanceMeters} when the caller is a jobseeker with a stored
 *       location, computed via haversine in-process.</li>
 * </ul>
 */
@Service
public class JobService {

    private static final Logger LOG = LoggerFactory.getLogger(JobService.class);

    /** Unverified employers are limited to this many simultaneous ACTIVE jobs. */
    public static final int UNVERIFIED_ACTIVE_LIMIT = 2;

    private final JobRepository jobs;
    private final EmployerProfileService employers;
    private final SlugGenerator slugs;
    private final JobValidator validator;
    private final CurrentUser currentUser;
    private final JobseekerLocationLookup jobseekerLocations;
    private final int defaultExpiryDays;

    public JobService(final JobRepository jobs,
                      final EmployerProfileService employers,
                      final SlugGenerator slugs,
                      final JobValidator validator,
                      final CurrentUser currentUser,
                      final JobseekerLocationLookup jobseekerLocations,
                      final AppProperties props) {
        this.jobs = jobs;
        this.employers = employers;
        this.slugs = slugs;
        this.validator = validator;
        this.currentUser = currentUser;
        this.jobseekerLocations = jobseekerLocations;
        this.defaultExpiryDays = props.job().defaultExpiryDays();
    }

    // =====================================================================
    // Create / update
    // =====================================================================
    @Transactional
    public JobResponse create(final JobRequest req) {
        validator.validate(req);
        final EmployerProfile owner = employers.loadOwnedBy(currentUser.requireId());

        final Job j = new Job();
        j.setEmployer(owner);
        j.setSlug(slugs.generate(req.title()));
        applyMutableFields(j, req);
        // New jobs always start as DRAFT — the employer must explicitly publish.
        j.setStatus(JobStatus.DRAFT);
        if (j.getExpiresAt() == null) {
            j.setExpiresAt(OffsetDateTime.now().plusDays(defaultExpiryDays));
        }

        final Job saved = jobs.save(j);
        LOG.info("Created job id={} employerId={} status=DRAFT", saved.getId(), owner.getId());
        return JobResponse.from(saved);
    }

    @Transactional
    @CacheEvict(value = "job-by-id", key = "#id")
    public JobResponse update(final UUID id, final JobRequest req) {
        validator.validate(req);
        final Job j = ownedJob(id);
        if (!j.getStatus().isEditableByOwner()) {
            throw new ConflictException("Jobs in status " + j.getStatus() + " are not editable");
        }
        applyMutableFields(j, req);
        return JobResponse.from(jobs.save(j));
    }

    private void applyMutableFields(final Job j, final JobRequest req) {
        j.setTitle(req.title().trim());
        j.setDescription(req.description().trim());
        j.setResponsibilities(blankToNull(req.responsibilities()));
        j.setRequirements(blankToNull(req.requirements()));
        if (req.skillsRequired() != null) {
            j.setSkillsRequired(new java.util.ArrayList<>(req.skillsRequired()));
        }
        j.setJobType(req.jobType());
        j.setWorkMode(req.workMode());
        if (req.experienceMin() != null) j.setExperienceMin(req.experienceMin());
        if (req.experienceMax() != null) j.setExperienceMax(req.experienceMax());
        j.setSalaryMin(req.salaryMin());
        j.setSalaryMax(req.salaryMax());
        j.setSalaryPeriod(req.salaryPeriod());
        if (req.currency() != null && !req.currency().isBlank()) j.setCurrency(req.currency());
        j.setLocation(GeoUtils.toPoint(req.location()));
        j.setAddress(blankToNull(req.address()));
        j.setCity(blankToNull(req.city()));
        j.setState(blankToNull(req.state()));
        j.setCountry(blankToNull(req.country()));
        j.setPincode(blankToNull(req.pincode()));
        if (req.vacancies() != null) j.setVacancies(req.vacancies());
        if (req.expiresAt() != null)  j.setExpiresAt(req.expiresAt());
    }

    // =====================================================================
    // Lifecycle transitions
    // =====================================================================
    @Transactional
    @CacheEvict(value = "job-by-id", key = "#id")
    public JobResponse publish(final UUID id) {
        final Job j = ownedJob(id);
        if (j.getStatus() == JobStatus.ACTIVE) return JobResponse.from(j);
        if (j.getStatus() == JobStatus.CLOSED || j.getStatus() == JobStatus.REJECTED) {
            throw new ConflictException("Cannot publish a job in status " + j.getStatus());
        }
        final EmployerProfile owner = j.getEmployer();
        if (owner.isVerified()) {
            // Verified path: straight to ACTIVE, no limit.
            j.markActive();
        } else {
            // Unverified path: enqueue for admin moderation.
            j.setStatus(JobStatus.PENDING_REVIEW);
        }
        final Job saved = jobs.save(j);
        LOG.info("Published job id={} -> {}", saved.getId(), saved.getStatus());
        return JobResponse.from(saved);
    }

    /**
     * Used by admin moderation. Forces the job to ACTIVE regardless of
     * employer-verified status, but still enforces the unverified active
     * limit so an admin approval cannot accidentally bypass the rule.
     */
    @Transactional
    @CacheEvict(value = "job-by-id", key = "#id")
    public JobResponse forcePublishAsAdmin(final UUID id) {
        final Job j = jobs.findById(id).orElseThrow(() -> new NotFoundException("Job not found"));
        if (j.getStatus() == JobStatus.ACTIVE || j.getStatus() == JobStatus.CLOSED) {
            return JobResponse.from(j);
        }
        enforceActiveLimitIfUnverified(j.getEmployer());
        j.markActive();
        return JobResponse.from(jobs.save(j));
    }

    @Transactional
    @CacheEvict(value = "job-by-id", key = "#id")
    public JobResponse pause(final UUID id) {
        final Job j = ownedJob(id);
        if (j.getStatus() != JobStatus.ACTIVE) {
            throw new ConflictException("Only ACTIVE jobs may be paused");
        }
        j.setStatus(JobStatus.PAUSED);
        return JobResponse.from(jobs.save(j));
    }

    @Transactional
    @CacheEvict(value = "job-by-id", key = "#id")
    public JobResponse resume(final UUID id) {
        final Job j = ownedJob(id);
        if (j.getStatus() != JobStatus.PAUSED) {
            throw new ConflictException("Only PAUSED jobs may be resumed");
        }
        if (!j.getEmployer().isVerified()) {
            enforceActiveLimitIfUnverified(j.getEmployer());
        }
        j.markActive();
        return JobResponse.from(jobs.save(j));
    }

    @Transactional
    @CacheEvict(value = "job-by-id", key = "#id")
    public JobResponse close(final UUID id) {
        final Job j = ownedJob(id);
        if (j.getStatus() == JobStatus.CLOSED) return JobResponse.from(j);
        j.setStatus(JobStatus.CLOSED);
        return JobResponse.from(jobs.save(j));
    }

    /**
     * Two-active-jobs rule. Counts current ACTIVE jobs for the employer and
     * refuses the transition if it would exceed {@link #UNVERIFIED_ACTIVE_LIMIT}.
     * Always a no-op for verified employers.
     */
    private void enforceActiveLimitIfUnverified(final EmployerProfile employer) {
        if (employer.isVerified()) return;
        final long active = jobs.countByEmployerIdAndStatus(employer.getId(), JobStatus.ACTIVE);
        if (active >= UNVERIFIED_ACTIVE_LIMIT) {
            throw new ConflictException(
                    "Unverified employers may only have " + UNVERIFIED_ACTIVE_LIMIT
                            + " active jobs at once. Pause or close another job, or get verified.");
        }
    }

    // =====================================================================
    // Reads
    // =====================================================================
    @Transactional(readOnly = true)
    @Cacheable(value = "job-by-id", key = "#id")
    public JobResponse byId(final UUID id) {
        final Job j = jobs.findById(id)
                .orElseThrow(() -> new NotFoundException("Job not found"));
        return JobResponse.from(j, distanceToCallerOrNull(j));
    }

    @Transactional
    public JobResponse bySlugAndCount(final String slug) {
        final Job j = jobs.findBySlug(slug)
                .orElseThrow(() -> new NotFoundException("Job not found"));
        if (j.getStatus() == JobStatus.ACTIVE) {
            jobs.incrementViewCount(j.getId());
            j.setViewCount(j.getViewCount() + 1);
        }
        return JobResponse.from(j, distanceToCallerOrNull(j));
    }

    @Transactional(readOnly = true)
    public Page<JobResponse> myJobs(final JobStatus statusFilter, final int page, final int size) {
        final EmployerProfile owner = employers.loadOwnedBy(currentUser.requireId());
        final Pageable pageable = PageRequest.of(page, Math.min(size, 100),
                Sort.by(Sort.Direction.DESC, "createdAt"));
        final Page<Job> result = (statusFilter == null)
                ? jobs.findByEmployerId(owner.getId(), pageable)
                : jobs.findByEmployerIdAndStatus(owner.getId(), statusFilter, pageable);
        return result.map(JobResponse::from);
    }

    /**
     * Compute distance (metres) from the calling jobseeker's stored location
     * to the job's location. {@code null} when caller is anonymous, not a
     * jobseeker, or has no location on file.
     */
    private Double distanceToCallerOrNull(final Job job) {
        return currentUser.get()
                .filter(u -> u.role() == UserRole.JOBSEEKER)
                .map(u -> jobseekerLocations.findCurrentLocation(u.id()))
                .map(p -> haversineMeters(p, job.getLocation()))
                .orElse(null);
    }

    private static Double haversineMeters(final Point caller, final Point jobLocation) {
        if (caller == null || jobLocation == null) return null;
        return GeoUtils.haversineKm(
                caller.getY(),       caller.getX(),
                jobLocation.getY(),  jobLocation.getX()) * 1000.0;
    }

    // =====================================================================
    // Helpers
    // =====================================================================
    /** Load a job and verify ownership by the caller. */
    private Job ownedJob(final UUID id) {
        final EmployerProfile owner = employers.loadOwnedBy(currentUser.requireId());
        final Job j = jobs.findById(id)
                .orElseThrow(() -> new NotFoundException("Job not found"));
        if (j.getEmployer() == null || !j.getEmployer().getId().equals(owner.getId())) {
            throw new ForbiddenException("Job does not belong to the caller");
        }
        return j;
    }

    private static String blankToNull(final String s) {
        if (s == null) return null;
        final String t = s.trim();
        return t.isEmpty() ? null : t;
    }
}
