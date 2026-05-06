package com.nearjobs.user.domain;

/** Account status. Mirrors the {@code user_status} Postgres enum. */
public enum UserStatus {
    /** Normal, fully-functional account. */
    ACTIVE,
    /** Temporarily blocked by an admin; can be reactivated. */
    SUSPENDED,
    /** Soft-deleted account; PII anonymised after retention window. */
    DELETED;

    public boolean isActive() { return this == ACTIVE; }
}
