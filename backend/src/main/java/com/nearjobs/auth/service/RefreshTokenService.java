package com.nearjobs.auth.service;

import com.nearjobs.auth.domain.RefreshToken;
import com.nearjobs.auth.repository.RefreshTokenRepository;
import com.nearjobs.common.config.AppProperties;
import com.nearjobs.user.domain.User;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.OffsetDateTime;
import java.util.Base64;
import java.util.Optional;

/**
 * Manages opaque refresh tokens. Tokens are random 256-bit values that the
 * client receives in plaintext exactly once; the server stores only the
 * SHA-256 hash. Refresh-token rotation is enforced by revoking the row
 * whenever it is used and inserting a fresh one.
 */
@Service
public class RefreshTokenService {

    private static final SecureRandom RNG = new SecureRandom();

    private final RefreshTokenRepository repo;
    private final Duration ttl;

    public RefreshTokenService(final RefreshTokenRepository repo, final AppProperties props) {
        this.repo = repo;
        this.ttl  = Duration.ofDays(props.jwt().refreshTtlDays());
    }

    @Transactional
    public Issued issue(final User user, final String deviceInfo, final String ipAddress) {
        final String plain = randomToken();
        final RefreshToken row = new RefreshToken();
        row.setUser(user);
        row.setTokenHash(sha256(plain));
        row.setDeviceInfo(deviceInfo);
        row.setIpAddress(ipAddress);
        row.setExpiresAt(OffsetDateTime.now().plus(ttl));
        repo.save(row);
        return new Issued(plain, row.getExpiresAt());
    }

    /**
     * Validate a refresh token, revoke it (rotation), and issue a fresh one
     * for the same user. Returns {@link Optional#empty()} if the token is
     * unknown, expired, or already revoked.
     */
    @Transactional
    public Optional<Rotated> rotate(final String presented, final String deviceInfo, final String ipAddress) {
        final String hash = sha256(presented);
        return repo.findByTokenHash(hash)
                .filter(RefreshToken::isActive)
                .map(existing -> {
                    existing.revoke();
                    repo.save(existing);
                    final Issued next = issue(existing.getUser(), deviceInfo, ipAddress);
                    return new Rotated(existing.getUser(), next.token(), next.expiresAt());
                });
    }

    @Transactional
    public boolean revoke(final String presented) {
        final String hash = sha256(presented);
        return repo.findByTokenHash(hash)
                .map(t -> { t.revoke(); repo.save(t); return true; })
                .orElse(false);
    }

    @Transactional
    public int revokeAllForUser(final java.util.UUID userId) {
        return repo.revokeAllForUser(userId, OffsetDateTime.now());
    }

    private static String randomToken() {
        final byte[] bytes = new byte[32];
        RNG.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    public static String sha256(final String input) {
        try {
            final MessageDigest md = MessageDigest.getInstance("SHA-256");
            final byte[] digest = md.digest(input.getBytes(StandardCharsets.UTF_8));
            return Base64.getEncoder().encodeToString(digest);
        } catch (final NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 unavailable", e);
        }
    }

    public record Issued(String token, OffsetDateTime expiresAt) {}
    public record Rotated(User user, String token, OffsetDateTime expiresAt) {}
}
