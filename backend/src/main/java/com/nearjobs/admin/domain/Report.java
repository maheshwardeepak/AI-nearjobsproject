package com.nearjobs.admin.domain;

import com.nearjobs.user.domain.User;
import jakarta.persistence.*;

import java.time.OffsetDateTime;
import java.util.Objects;
import java.util.UUID;

/** A user-submitted moderation report (spam / fraud / inappropriate / etc.). */
@Entity
@Table(name = "reports", indexes = {
        @Index(name = "idx_reports_status_e",  columnList = "status, created_at"),
        @Index(name = "idx_reports_target_e",  columnList = "target_type, target_id")
})
public class Report {

    @Id
    @GeneratedValue
    @Column(updatable = false, nullable = false)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "reporter_id", nullable = false)
    private User reporter;

    @Enumerated(EnumType.STRING)
    @Column(name = "target_type", nullable = false, length = 20)
    private ReportTarget targetType;

    @Column(name = "target_id", nullable = false)
    private UUID targetId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private ReportReason reason;

    @Column(columnDefinition = "text")
    private String details;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private ReportStatus status = ReportStatus.OPEN;

    @Column(name = "admin_notes", columnDefinition = "text")
    private String adminNotes;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "resolved_by")
    private User resolvedBy;

    @Column(name = "created_at", nullable = false, updatable = false)
    private OffsetDateTime createdAt = OffsetDateTime.now();

    @Column(name = "resolved_at")
    private OffsetDateTime resolvedAt;

    public void resolve(final User admin, final String notes, final boolean dismissed) {
        this.status = dismissed ? ReportStatus.DISMISSED : ReportStatus.RESOLVED;
        this.resolvedBy = admin;
        this.adminNotes = notes;
        this.resolvedAt = OffsetDateTime.now();
    }

    public UUID getId()                                { return id; }
    public void setId(final UUID id)                   { this.id = id; }
    public User getReporter()                          { return reporter; }
    public void setReporter(final User reporter)       { this.reporter = reporter; }
    public ReportTarget getTargetType()                { return targetType; }
    public void setTargetType(final ReportTarget t)    { this.targetType = t; }
    public UUID getTargetId()                          { return targetId; }
    public void setTargetId(final UUID id)             { this.targetId = id; }
    public ReportReason getReason()                    { return reason; }
    public void setReason(final ReportReason reason)   { this.reason = reason; }
    public String getDetails()                         { return details; }
    public void setDetails(final String d)             { this.details = d; }
    public ReportStatus getStatus()                    { return status; }
    public void setStatus(final ReportStatus s)        { this.status = s; }
    public String getAdminNotes()                      { return adminNotes; }
    public void setAdminNotes(final String a)          { this.adminNotes = a; }
    public User getResolvedBy()                        { return resolvedBy; }
    public void setResolvedBy(final User u)            { this.resolvedBy = u; }
    public OffsetDateTime getCreatedAt()               { return createdAt; }
    public void setCreatedAt(final OffsetDateTime c)   { this.createdAt = c; }
    public OffsetDateTime getResolvedAt()              { return resolvedAt; }
    public void setResolvedAt(final OffsetDateTime r)  { this.resolvedAt = r; }

    @Override public boolean equals(final Object o) {
        if (this == o) return true;
        if (!(o instanceof Report other)) return false;
        return id != null && id.equals(other.id);
    }
    @Override public int hashCode() { return Objects.hashCode(id); }
}
