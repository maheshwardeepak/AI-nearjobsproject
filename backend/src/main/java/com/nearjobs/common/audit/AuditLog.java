package com.nearjobs.common.audit;

import jakarta.persistence.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.OffsetDateTime;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

/**
 * Append-only audit record. Written by {@code AuditService} for every
 * privileged action (admin moderation, account deletion, role change, …).
 * Retention is two years per the compliance plan; cold-storage archival is
 * triggered by a scheduled job.
 */
@Entity
@Table(name = "audit_logs", indexes = {
        @Index(name = "idx_audit_actor_e",   columnList = "actor_id, created_at"),
        @Index(name = "idx_audit_entity_e",  columnList = "entity_type, entity_id, created_at")
})
public class AuditLog {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(updatable = false, nullable = false)
    private Long id;

    @Column(name = "actor_id")
    private UUID actorId;

    @Column(nullable = false, length = 100)
    private String action;

    @Column(name = "entity_type", nullable = false, length = 50)
    private String entityType;

    @Column(name = "entity_id")
    private UUID entityId;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(columnDefinition = "jsonb")
    private Map<String, Object> changes = new HashMap<>();

    @Column(name = "ip_address", length = 45)
    private String ipAddress;

    @Column(name = "user_agent", length = 500)
    private String userAgent;

    @Column(name = "created_at", nullable = false, updatable = false)
    private OffsetDateTime createdAt = OffsetDateTime.now();

    public Long getId()                                { return id; }
    public void setId(final Long id)                   { this.id = id; }
    public UUID getActorId()                           { return actorId; }
    public void setActorId(final UUID actorId)         { this.actorId = actorId; }
    public String getAction()                          { return action; }
    public void setAction(final String action)         { this.action = action; }
    public String getEntityType()                      { return entityType; }
    public void setEntityType(final String e)          { this.entityType = e; }
    public UUID getEntityId()                          { return entityId; }
    public void setEntityId(final UUID entityId)       { this.entityId = entityId; }
    public Map<String, Object> getChanges()            { return changes; }
    public void setChanges(final Map<String, Object> c){ this.changes = c; }
    public String getIpAddress()                       { return ipAddress; }
    public void setIpAddress(final String i)           { this.ipAddress = i; }
    public String getUserAgent()                       { return userAgent; }
    public void setUserAgent(final String u)           { this.userAgent = u; }
    public OffsetDateTime getCreatedAt()               { return createdAt; }
    public void setCreatedAt(final OffsetDateTime c)   { this.createdAt = c; }

    @Override public boolean equals(final Object o) {
        if (this == o) return true;
        if (!(o instanceof AuditLog other)) return false;
        return id != null && id.equals(other.id);
    }
    @Override public int hashCode() { return Objects.hashCode(id); }
}
