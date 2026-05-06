package com.nearjobs.user.domain;

import com.nearjobs.common.audit.Auditable;
import jakarta.persistence.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.OffsetDateTime;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

/**
 * Top-level account record. Holds identity, role, status and notification
 * preferences shared across jobseekers, employers and admins. Domain-specific
 * data lives in the matching profile entity (one-to-one).
 */
@Entity
@Table(name = "users", indexes = {
        @Index(name = "idx_users_role_e",   columnList = "role"),
        @Index(name = "idx_users_status_e", columnList = "status"),
        @Index(name = "idx_users_email_e",  columnList = "email")
})
public class User extends Auditable {

    @Id
    @GeneratedValue
    @Column(updatable = false, nullable = false)
    private UUID id;

    @Column(nullable = false, unique = true, length = 15)
    private String phone;

    @Column(unique = true, length = 255)
    private String email;

    /** BCrypt hash of the optional password fallback. Null when the user only logs in via OTP. */
    @Column(name = "password_hash", length = 255)
    private String passwordHash;

    @Column(name = "full_name", length = 120)
    private String fullName;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private UserRole role;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private UserStatus status = UserStatus.ACTIVE;

    @Column(name = "phone_verified", nullable = false)
    private boolean phoneVerified = false;

    @Column(name = "email_verified", nullable = false)
    private boolean emailVerified = false;

    @Column(name = "profile_picture_url", length = 500)
    private String profilePictureUrl;

    @Column(nullable = false, length = 10)
    private String locale = "en";

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "notification_prefs", columnDefinition = "jsonb")
    private Map<String, Object> notificationPrefs = defaultNotificationPrefs();

    @Column(name = "last_login_at")
    private OffsetDateTime lastLoginAt;

    // ---- helpers ----
    public static Map<String, Object> defaultNotificationPrefs() {
        final Map<String, Object> defaults = new HashMap<>();
        defaults.put("email",  true);
        defaults.put("sms",    true);
        defaults.put("push",   false);
        defaults.put("in_app", true);
        return defaults;
    }

    public void recordLogin(final OffsetDateTime when) { this.lastLoginAt = when; }
    public boolean isVerified()                        { return phoneVerified; }
    public boolean isActive()                          { return status == UserStatus.ACTIVE; }

    // ---- getters / setters ----
    public UUID getId()                                { return id; }
    public void setId(final UUID id)                   { this.id = id; }
    public String getPhone()                           { return phone; }
    public void setPhone(final String phone)           { this.phone = phone; }
    public String getEmail()                           { return email; }
    public void setEmail(final String email)           { this.email = email; }
    public String getPasswordHash()                    { return passwordHash; }
    public void setPasswordHash(final String h)        { this.passwordHash = h; }
    public String getFullName()                        { return fullName; }
    public void setFullName(final String fullName)     { this.fullName = fullName; }
    public UserRole getRole()                          { return role; }
    public void setRole(final UserRole role)           { this.role = role; }
    public UserStatus getStatus()                      { return status; }
    public void setStatus(final UserStatus status)     { this.status = status; }
    public boolean isPhoneVerified()                   { return phoneVerified; }
    public void setPhoneVerified(final boolean v)      { this.phoneVerified = v; }
    public boolean isEmailVerified()                   { return emailVerified; }
    public void setEmailVerified(final boolean v)      { this.emailVerified = v; }
    public String getProfilePictureUrl()               { return profilePictureUrl; }
    public void setProfilePictureUrl(final String u)   { this.profilePictureUrl = u; }
    public String getLocale()                          { return locale; }
    public void setLocale(final String locale)         { this.locale = locale; }
    public Map<String, Object> getNotificationPrefs()  { return notificationPrefs; }
    public void setNotificationPrefs(final Map<String, Object> p) { this.notificationPrefs = p; }
    public OffsetDateTime getLastLoginAt()             { return lastLoginAt; }
    public void setLastLoginAt(final OffsetDateTime t) { this.lastLoginAt = t; }

    @Override public boolean equals(final Object o) {
        if (this == o) return true;
        if (!(o instanceof User other)) return false;
        return id != null && id.equals(other.id);
    }
    @Override public int hashCode() { return Objects.hashCode(id); }
}
