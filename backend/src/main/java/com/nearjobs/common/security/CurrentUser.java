package com.nearjobs.common.security;

import com.nearjobs.auth.jwt.AuthenticatedUser;
import com.nearjobs.common.exception.UnauthorizedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

import java.util.Optional;
import java.util.UUID;

/**
 * Convenience accessor that resolves the {@link AuthenticatedUser} placed in
 * the security context by {@code JwtAuthenticationFilter}. Services use this
 * instead of injecting {@code Authentication} directly so they remain easy
 * to unit-test.
 */
@Component
public class CurrentUser {

    public Optional<AuthenticatedUser> get() {
        final Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !(auth.getPrincipal() instanceof AuthenticatedUser u)) {
            return Optional.empty();
        }
        return Optional.of(u);
    }

    public AuthenticatedUser require() {
        return get().orElseThrow(() -> new UnauthorizedException("Authentication required"));
    }

    public UUID requireId() { return require().id(); }
}
