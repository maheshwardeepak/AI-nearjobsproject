package com.nearjobs.auth.domain;

import com.nearjobs.user.domain.User;
import jakarta.persistence.*;

import java.time.OffsetDateTime;
import java.util.Objects;
import java.util.UUID;

/**
 * Persisted, hashed refresh-token grant. Rotation is implemented by revoking
 * the previous row (setting {@code revoked_at}) and inserting a fresh one
 * during {@code POST /auth/refresh}.
 */
@Entity
@Table(name = "refresh_tokens", indexes = {
        @Index(name = "idx_refresh_user_e",     columnList = "user_id"),
        @Index(name = "idx_refresh_expires_e",  columnList = "expires_at")
})
public class RefreshToken {

    @Id
    @GeneratedValue
    @Column(updatable = false, nullable = false)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Column(name = "token_hash", nullable = false, unique = true, length = 255)
    private String tokenHash;

    @Column(name = "device_info", length = 500)
    private String deviceInfo;

    @Column(name = "ip_address", length = 45)
    private String ipAddress;

    @Column(name = "expires_at", nullable = false)
    private OffsetDateTime expiresAt;

    @Column(name = "revoked_at")
    private OffsetDateTime revokedAt;

    @Column(name = "created_at", nullable = false, updatable = false)
    private OffsetDateTime createdAt = OffsetDateTime.now();

    public boolean isActive() {
        return revokedAt == null && OffsetDateTime.now().isBefore(expiresAt);
    }
    public void revoke() { this.revokedAt = OffsetDateTime.now(); }

    public UUID getId()                                { return id; }
    public void setId(final UUID id)                   { this.id = id; }
    public User getUser()                              { return user; }
    public void setUser(final User user)               { this.user = user; }
    public String getTokenHash()                       { return tokenHash; }
    public void setTokenHash(final String t)           { this.tokenHash = t; }
    public String getDeviceInfo()                      { return deviceInfo; }
    public void setDeviceInfo(final String d)          { this.deviceInfo = d; }
    public String getIpAddress()                       { return ipAddress; }
    public void setIpAddress(final String i)           { this.ipAddress = i; }
    public OffsetDateTime getExpiresAt()               { return expiresAt; }
    public void setExpiresAt(final OffsetDateTime e)   { this.expiresAt = e; }
    public OffsetDateTime getRevokedAt()               { return revokedAt; }
    public void setRevokedAt(final OffsetDateTime r)   { this.revokedAt = r; }
    public OffsetDateTime getCreatedAt()               { return createdAt; }
    public void setCreatedAt(final OffsetDateTime c)   { this.createdAt = c; }

    @Override public boolean equals(final Object o) {
        if (this == o) return true;
        if (!(o instanceof RefreshToken other)) return false;
        return id != null && id.equals(other.id);
    }
    @Override public int hashCode() { return Objects.hashCode(id); }
}
