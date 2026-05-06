package com.nearjobs.job.service;

import com.nearjobs.common.exception.ConflictException;
import com.nearjobs.common.exception.NotFoundException;
import com.nearjobs.common.security.CurrentUser;
import com.nearjobs.job.domain.Job;
import com.nearjobs.job.domain.JobStatus;
import com.nearjobs.job.domain.SavedJob;
import com.nearjobs.job.dto.SavedJobResponse;
import com.nearjobs.job.repository.JobRepository;
import com.nearjobs.job.repository.SavedJobRepository;
import com.nearjobs.user.domain.JobseekerProfile;
import com.nearjobs.user.service.JobseekerProfileService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

/**
 * Save/unsave/list bookmarks for a jobseeker. Backed by the unique constraint
 * {@code (jobseeker_id, job_id)} so duplicate saves are a 409, not a silent
 * no-op.
 */
@Service
public class SavedJobService {

    private final SavedJobRepository savedJobs;
    private final JobRepository jobs;
    private final JobseekerProfileService jobseekers;
    private final CurrentUser currentUser;

    public SavedJobService(final SavedJobRepository savedJobs,
                           final JobRepository jobs,
                           final JobseekerProfileService jobseekers,
                           final CurrentUser currentUser) {
        this.savedJobs = savedJobs;
        this.jobs = jobs;
        this.jobseekers = jobseekers;
        this.currentUser = currentUser;
    }

    @Transactional
    public SavedJobResponse save(final UUID jobId) {
        final UUID userId = currentUser.requireId();
        final JobseekerProfile p = jobseekers.loadOwnedBy(userId);
        final Job job = jobs.findById(jobId)
                .orElseThrow(() -> new NotFoundException("Job not found"));
        if (job.getStatus() != JobStatus.ACTIVE) {
            throw new ConflictException("Cannot save a job that is not ACTIVE");
        }
        if (savedJobs.existsByJobseekerIdAndJobId(p.getId(), jobId)) {
            throw new ConflictException("Job is already saved");
        }
        final SavedJob s = new SavedJob();
        s.setJobseeker(p);
        s.setJob(job);
        return SavedJobResponse.from(savedJobs.save(s));
    }

    @Transactional
    public void unsave(final UUID jobId) {
        final UUID userId = currentUser.requireId();
        final JobseekerProfile p = jobseekers.loadOwnedBy(userId);
        if (!savedJobs.existsByJobseekerIdAndJobId(p.getId(), jobId)) {
            throw new NotFoundException("Saved job not found");
        }
        savedJobs.deleteByJobseekerIdAndJobId(p.getId(), jobId);
    }

    @Transactional(readOnly = true)
    public Page<SavedJobResponse> list(final int page, final int size) {
        final UUID userId = currentUser.requireId();
        final JobseekerProfile p = jobseekers.loadOwnedBy(userId);
        return savedJobs.findByJobseekerId(p.getId(),
                        PageRequest.of(Math.max(0, page), Math.min(Math.max(1, size), 100),
                                Sort.by(Sort.Direction.DESC, "savedAt")))
                .map(SavedJobResponse::from);
    }

    @Transactional(readOnly = true)
    public long count() {
        final JobseekerProfile p = jobseekers.loadOwnedBy(currentUser.requireId());
        return savedJobs.countByJobseekerId(p.getId());
    }
}
