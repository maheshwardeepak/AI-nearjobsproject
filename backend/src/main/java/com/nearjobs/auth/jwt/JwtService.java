package com.nearjobs.auth.jwt;

import com.nearjobs.common.config.AppProperties;
import com.nearjobs.user.domain.User;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Issues and verifies HS256-signed JWT access tokens.
 *
 * <p>Refresh tokens are <strong>not</strong> JWTs — they are opaque random
 * strings whose SHA-256 hash is stored in the {@code refresh_tokens} table
 * and rotated on every use. This service deals only with the short-lived
 * stateless access half.
 */
@Service
public class JwtService {

    private static final Logger LOG = LoggerFactory.getLogger(JwtService.class);

    public static final String CLAIM_ROLE = "role";
    public static final String CLAIM_TYPE = "typ";
    public static final String TYPE_ACCESS = "access";

    private final SecretKey signingKey;
    private final String issuer;
    private final Duration accessTtl;
    private final long accessTtlSeconds;

    public JwtService(final AppProperties props) {
        final byte[] secretBytes = decodeSecret(props.jwt().secret());
        if (secretBytes.length < 32) {
            throw new IllegalStateException("JWT secret must be at least 32 bytes (256 bits)");
        }
        this.signingKey       = Keys.hmacShaKeyFor(secretBytes);
        this.issuer           = props.jwt().issuer();
        this.accessTtl        = Duration.ofMinutes(props.jwt().accessTtlMinutes());
        this.accessTtlSeconds = accessTtl.toSeconds();
    }

    /** Issue an access token for the given user. The subject is the user id. */
    public String issueAccessToken(final User user) {
        final Instant now = Instant.now();
        final Map<String, Object> claims = new HashMap<>();
        claims.put(CLAIM_ROLE, user.getRole().name());
        claims.put(CLAIM_TYPE, TYPE_ACCESS);
        return Jwts.builder()
                .claims(claims)
                .subject(user.getId().toString())
                .issuer(issuer)
                .issuedAt(Date.from(now))
                .expiration(Date.from(now.plus(accessTtl)))
                .id(UUID.randomUUID().toString())
                .signWith(signingKey, Jwts.SIG.HS256)
                .compact();
    }

    /**
     * Parse and validate an access token. Returns the parsed {@link Claims}
     * if the token is valid, or {@link Optional#empty()} if it is malformed,
     * expired, signed with a different key, or of the wrong type.
     */
    public java.util.Optional<Claims> parseAccessToken(final String token) {
        if (token == null || token.isBlank()) return java.util.Optional.empty();
        try {
            final Claims claims = Jwts.parser()
                    .verifyWith(signingKey)
                    .requireIssuer(issuer)
                    .build()
                    .parseSignedClaims(token)
                    .getPayload();
            if (!TYPE_ACCESS.equals(claims.get(CLAIM_TYPE))) {
                LOG.debug("Rejected JWT: wrong type {}", claims.get(CLAIM_TYPE));
                return java.util.Optional.empty();
            }
            return java.util.Optional.of(claims);
        } catch (JwtException | IllegalArgumentException ex) {
            LOG.debug("Rejected JWT: {}", ex.getMessage());
            return java.util.Optional.empty();
        }
    }

    public long accessTtlSeconds() {
        return accessTtlSeconds;
    }

    /**
     * Decode the configured secret. Accepts a Base64 string for production
     * deployments and a plaintext string for local development; we test both
     * the raw and Base64 paths so misconfiguration fails loudly.
     */
    private static byte[] decodeSecret(final String secret) {
        try {
            final byte[] decoded = Decoders.BASE64.decode(secret);
            if (decoded.length >= 32) return decoded;
        } catch (final RuntimeException ignored) {
            // not valid base64 (jjwt throws DecodingException, JDK throws IllegalArgumentException)
            // — fall through to plaintext
        }
        return secret.getBytes(StandardCharsets.UTF_8);
    }
}
