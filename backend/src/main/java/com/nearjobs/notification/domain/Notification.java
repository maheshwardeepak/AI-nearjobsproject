package com.nearjobs.notification.domain;

import com.nearjobs.user.domain.User;
import jakarta.persistence.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.OffsetDateTime;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

/**
 * Persisted notification. {@code IN_APP} notifications are queried directly;
 * {@code EMAIL}/{@code SMS}/{@code PUSH} entries are written for traceability
 * and the actual send is performed by the matching channel adapter.
 */
@Entity
@Table(name = "notifications", indexes = {
        @Index(name = "idx_notifications_user_e", columnList = "user_id, created_at")
})
public class Notification {

    @Id
    @GeneratedValue
    @Column(updatable = false, nullable = false)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 40)
    private NotificationType type;

    @Column(nullable = false, length = 200)
    private String title;

    @Column(columnDefinition = "text")
    private String body;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(columnDefinition = "jsonb")
    private Map<String, Object> payload = new HashMap<>();

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private NotificationChannel channel = NotificationChannel.IN_APP;

    @Column(nullable = false)
    private boolean delivered = false;

    @Column(name = "read_at")
    private OffsetDateTime readAt;

    @Column(name = "created_at", nullable = false, updatable = false)
    private OffsetDateTime createdAt = OffsetDateTime.now();

    public boolean isUnread() { return readAt == null; }

    public void markRead() {
        if (readAt == null) readAt = OffsetDateTime.now();
    }

    public void markDelivered() { this.delivered = true; }

    // ---- getters / setters ----
    public UUID getId()                                { return id; }
    public void setId(final UUID id)                   { this.id = id; }
    public User getUser()                              { return user; }
    public void setUser(final User user)               { this.user = user; }
    public NotificationType getType()                  { return type; }
    public void setType(final NotificationType type)   { this.type = type; }
    public String getTitle()                           { return title; }
    public void setTitle(final String title)           { this.title = title; }
    public String getBody()                            { return body; }
    public void setBody(final String body)             { this.body = body; }
    public Map<String, Object> getPayload()            { return payload; }
    public void setPayload(final Map<String, Object> p){ this.payload = p; }
    public NotificationChannel getChannel()            { return channel; }
    public void setChannel(final NotificationChannel c){ this.channel = c; }
    public boolean isDelivered()                       { return delivered; }
    public void setDelivered(final boolean d)          { this.delivered = d; }
    public OffsetDateTime getReadAt()                  { return readAt; }
    public void setReadAt(final OffsetDateTime r)      { this.readAt = r; }
    public OffsetDateTime getCreatedAt()               { return createdAt; }
    public void setCreatedAt(final OffsetDateTime c)   { this.createdAt = c; }

    @Override public boolean equals(final Object o) {
        if (this == o) return true;
        if (!(o instanceof Notification other)) return false;
        return id != null && id.equals(other.id);
    }
    @Override public int hashCode() { return Objects.hashCode(id); }
}
