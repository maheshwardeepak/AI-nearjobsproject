package com.nearjobs.application.domain;

import com.nearjobs.job.domain.Job;
import com.nearjobs.user.domain.JobseekerProfile;
import jakarta.persistence.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

/**
 * Single jobseeker → job application. The unique constraint
 * {@code (job_id, jobseeker_id)} prevents duplicate applications.
 *
 * <p>Status transitions are guarded by {@link ApplicationStatus#canTransitionTo}.
 * The full history is appended to {@code statusHistory} (a JSONB array of
 * {@code {status, at, by}} entries) so admins can audit lifecycle changes
 * without joining a separate table.
 */
@Entity
@Table(name = "applications", uniqueConstraints = {
        @UniqueConstraint(name = "uniq_application_e", columnNames = {"job_id", "jobseeker_id"})
}, indexes = {
        @Index(name = "idx_applications_status_e", columnList = "status"),
        @Index(name = "idx_applications_applied_e", columnList = "applied_at")
})
public class Application {

    @Id
    @GeneratedValue
    @Column(updatable = false, nullable = false)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "job_id", nullable = false)
    private Job job;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "jobseeker_id", nullable = false)
    private JobseekerProfile jobseeker;

    @Column(name = "cover_letter", columnDefinition = "text")
    private String coverLetter;

    @Column(name = "resume_url", length = 500)
    private String resumeUrl;

    @Column(name = "expected_salary", precision = 12, scale = 2)
    private BigDecimal expectedSalary;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private ApplicationStatus status = ApplicationStatus.SUBMITTED;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "status_history", columnDefinition = "jsonb")
    private List<Map<String, Object>> statusHistory = new ArrayList<>();

    @Column(name = "employer_notes", columnDefinition = "text")
    private String employerNotes;

    @Column(name = "applied_at", nullable = false, updatable = false)
    private OffsetDateTime appliedAt = OffsetDateTime.now();

    @Column(name = "updated_at", nullable = false)
    private OffsetDateTime updatedAt = OffsetDateTime.now();

    /**
     * Apply a status transition. Throws {@link IllegalStateException} if the
     * transition is not allowed; otherwise appends a history entry.
     */
    public void transitionTo(final ApplicationStatus next, final UUID actorId) {
        if (!status.canTransitionTo(next)) {
            throw new IllegalStateException(
                    "Illegal application transition: " + status + " -> " + next);
        }
        final Map<String, Object> entry = new HashMap<>();
        entry.put("from", status.name());
        entry.put("to",   next.name());
        entry.put("at",   OffsetDateTime.now().toString());
        entry.put("by",   actorId == null ? null : actorId.toString());
        statusHistory.add(entry);
        this.status = next;
        this.updatedAt = OffsetDateTime.now();
    }

    // ---- getters / setters ----
    public UUID getId()                                { return id; }
    public void setId(final UUID id)                   { this.id = id; }
    public Job getJob()                                { return job; }
    public void setJob(final Job job)                  { this.job = job; }
    public JobseekerProfile getJobseeker()             { return jobseeker; }
    public void setJobseeker(final JobseekerProfile p) { this.jobseeker = p; }
    public String getCoverLetter()                     { return coverLetter; }
    public void setCoverLetter(final String c)         { this.coverLetter = c; }
    public String getResumeUrl()                       { return resumeUrl; }
    public void setResumeUrl(final String r)           { this.resumeUrl = r; }
    public BigDecimal getExpectedSalary()              { return expectedSalary; }
    public void setExpectedSalary(final BigDecimal s)  { this.expectedSalary = s; }
    public ApplicationStatus getStatus()               { return status; }
    public void setStatus(final ApplicationStatus s)   { this.status = s; }
    public List<Map<String, Object>> getStatusHistory(){ return statusHistory; }
    public void setStatusHistory(final List<Map<String, Object>> h) { this.statusHistory = h; }
    public String getEmployerNotes()                   { return employerNotes; }
    public void setEmployerNotes(final String n)       { this.employerNotes = n; }
    public OffsetDateTime getAppliedAt()               { return appliedAt; }
    public void setAppliedAt(final OffsetDateTime a)   { this.appliedAt = a; }
    public OffsetDateTime getUpdatedAt()               { return updatedAt; }
    public void setUpdatedAt(final OffsetDateTime u)   { this.updatedAt = u; }

    @Override public boolean equals(final Object o) {
        if (this == o) return true;
        if (!(o instanceof Application other)) return false;
        return id != null && id.equals(other.id);
    }
    @Override public int hashCode() { return Objects.hashCode(id); }
}
