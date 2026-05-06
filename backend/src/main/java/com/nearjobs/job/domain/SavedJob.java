package com.nearjobs.job.domain;

import com.nearjobs.user.domain.JobseekerProfile;
import jakarta.persistence.*;

import java.time.OffsetDateTime;
import java.util.Objects;
import java.util.UUID;

/** A jobseeker bookmarking a job for later. Unique on (jobseeker, job). */
@Entity
@Table(name = "saved_jobs", uniqueConstraints = {
        @UniqueConstraint(name = "uniq_saved_job_e", columnNames = {"jobseeker_id", "job_id"})
})
public class SavedJob {

    @Id
    @GeneratedValue
    @Column(updatable = false, nullable = false)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "jobseeker_id", nullable = false)
    private JobseekerProfile jobseeker;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "job_id", nullable = false)
    private Job job;

    @Column(name = "saved_at", nullable = false, updatable = false)
    private OffsetDateTime savedAt = OffsetDateTime.now();

    public UUID getId()                                { return id; }
    public void setId(final UUID id)                   { this.id = id; }
    public JobseekerProfile getJobseeker()             { return jobseeker; }
    public void setJobseeker(final JobseekerProfile j) { this.jobseeker = j; }
    public Job getJob()                                { return job; }
    public void setJob(final Job job)                  { this.job = job; }
    public OffsetDateTime getSavedAt()                 { return savedAt; }
    public void setSavedAt(final OffsetDateTime s)     { this.savedAt = s; }

    @Override public boolean equals(final Object o) {
        if (this == o) return true;
        if (!(o instanceof SavedJob other)) return false;
        return id != null && id.equals(other.id);
    }
    @Override public int hashCode() { return Objects.hashCode(id); }
}
