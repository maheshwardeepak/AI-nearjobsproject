package com.nearjobs.auth.domain;

import jakarta.persistence.*;

import java.time.OffsetDateTime;
import java.util.Objects;
import java.util.UUID;

/**
 * Append-only audit row for OTP issuance. Live verification happens against a
 * Redis-stored token; this row is written when the OTP is issued (and updated
 * to record consumption / attempts) so we can trace abuse over time.
 */
@Entity
@Table(name = "otp_tokens", indexes = {
        @Index(name = "idx_otp_phone_e",   columnList = "phone"),
        @Index(name = "idx_otp_email_e",   columnList = "email"),
        @Index(name = "idx_otp_expires_e", columnList = "expires_at")
})
public class OtpToken {

    @Id
    @GeneratedValue
    @Column(updatable = false, nullable = false)
    private UUID id;

    @Column(length = 15)  private String phone;
    @Column(length = 255) private String email;

    @Column(name = "code_hash", nullable = false, length = 255)
    private String codeHash;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private OtpPurpose purpose;

    @Column(nullable = false)
    private int attempts = 0;

    @Column(name = "max_attempts", nullable = false)
    private int maxAttempts = 5;

    @Column(name = "expires_at", nullable = false)
    private OffsetDateTime expiresAt;

    @Column(name = "consumed_at")
    private OffsetDateTime consumedAt;

    @Column(name = "ip_address", length = 45)
    private String ipAddress;

    @Column(name = "created_at", nullable = false, updatable = false)
    private OffsetDateTime createdAt = OffsetDateTime.now();

    public boolean isExpired()  { return OffsetDateTime.now().isAfter(expiresAt); }
    public boolean isConsumed() { return consumedAt != null; }
    public boolean isExhausted(){ return attempts >= maxAttempts; }
    public void recordAttempt() { this.attempts++; }
    public void consume()       { this.consumedAt = OffsetDateTime.now(); }

    public UUID getId()                                { return id; }
    public void setId(final UUID id)                   { this.id = id; }
    public String getPhone()                           { return phone; }
    public void setPhone(final String phone)           { this.phone = phone; }
    public String getEmail()                           { return email; }
    public void setEmail(final String email)           { this.email = email; }
    public String getCodeHash()                        { return codeHash; }
    public void setCodeHash(final String h)            { this.codeHash = h; }
    public OtpPurpose getPurpose()                     { return purpose; }
    public void setPurpose(final OtpPurpose p)         { this.purpose = p; }
    public int getAttempts()                           { return attempts; }
    public void setAttempts(final int attempts)        { this.attempts = attempts; }
    public int getMaxAttempts()                        { return maxAttempts; }
    public void setMaxAttempts(final int max)          { this.maxAttempts = max; }
    public OffsetDateTime getExpiresAt()               { return expiresAt; }
    public void setExpiresAt(final OffsetDateTime e)   { this.expiresAt = e; }
    public OffsetDateTime getConsumedAt()              { return consumedAt; }
    public void setConsumedAt(final OffsetDateTime c)  { this.consumedAt = c; }
    public String getIpAddress()                       { return ipAddress; }
    public void setIpAddress(final String ip)          { this.ipAddress = ip; }
    public OffsetDateTime getCreatedAt()               { return createdAt; }
    public void setCreatedAt(final OffsetDateTime c)   { this.createdAt = c; }

    @Override public boolean equals(final Object o) {
        if (this == o) return true;
        if (!(o instanceof OtpToken other)) return false;
        return id != null && id.equals(other.id);
    }
    @Override public int hashCode() { return Objects.hashCode(id); }
}
