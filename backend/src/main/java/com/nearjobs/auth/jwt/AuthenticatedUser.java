package com.nearjobs.auth.jwt;

import com.nearjobs.user.domain.UserRole;

import java.util.UUID;

/**
 * Lightweight principal placed in the security context after JWT
 * verification. Domain layer code obtains the current user id and role
 * without touching the token payload directly.
 */
public record AuthenticatedUser(UUID id, UserRole role, String token) {
    public boolean hasRole(final UserRole r) { return role == r; }
}
