package com.nearjobs.auth.jwt;

import com.nearjobs.user.domain.UserRole;
import io.jsonwebtoken.Claims;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.List;
import java.util.UUID;

/**
 * Authentication filter that extracts a {@code Bearer} token from the
 * {@code Authorization} header, validates it via {@link JwtService}, and
 * populates the security context with an {@link AuthenticatedUser}.
 *
 * <p>The filter is silent on missing tokens — Spring Security's normal
 * authorisation rules then decide whether the request is allowed (e.g.
 * public health endpoints) or rejected with 401.
 */
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private static final String HEADER = "Authorization";
    private static final String PREFIX = "Bearer ";

    private final JwtService jwt;

    public JwtAuthenticationFilter(final JwtService jwt) { this.jwt = jwt; }

    @Override
    protected void doFilterInternal(final HttpServletRequest request,
                                    final HttpServletResponse response,
                                    final FilterChain chain) throws ServletException, IOException {
        final String header = request.getHeader(HEADER);
        if (header != null && header.startsWith(PREFIX)) {
            final String token = header.substring(PREFIX.length()).trim();
            jwt.parseAccessToken(token).ifPresent(claims -> apply(claims, token, request));
        }
        chain.doFilter(request, response);
    }

    private void apply(final Claims claims, final String token, final HttpServletRequest request) {
        if (SecurityContextHolder.getContext().getAuthentication() != null) return;

        try {
            final UUID userId = UUID.fromString(claims.getSubject());
            final UserRole role = UserRole.valueOf(String.valueOf(claims.get(JwtService.CLAIM_ROLE)));
            final var principal = new AuthenticatedUser(userId, role, token);
            final var authorities = List.of(new SimpleGrantedAuthority("ROLE_" + role.name()));
            final var auth = new UsernamePasswordAuthenticationToken(principal, null, authorities);
            auth.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));
            SecurityContextHolder.getContext().setAuthentication(auth);
        } catch (final IllegalArgumentException e) {
            // claims malformed — leave context anonymous
        }
    }
}
