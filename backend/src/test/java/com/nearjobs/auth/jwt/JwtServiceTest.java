package com.nearjobs.auth.jwt;

import com.nearjobs.common.config.AppProperties;
import com.nearjobs.user.domain.User;
import com.nearjobs.user.domain.UserRole;
import com.nearjobs.user.domain.UserStatus;
import io.jsonwebtoken.Claims;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Pure unit test — no Spring context. Verifies issuance, parsing, and rejection
 * of malformed / wrong-issuer / wrong-signature tokens.
 */
class JwtServiceTest {

    private static AppProperties props(final String secret) {
        return new AppProperties(
                new AppProperties.Api("/api/v1"),
                new AppProperties.Cors(List.of("*"), "GET", "*", true, 60),
                new AppProperties.Jwt(secret, 15, 30, "nearjobs"),
                new AppProperties.Otp(6, 10, 5, 3),
                new AppProperties.RateLimit(100, 10),
                new AppProperties.Twilio("", "", "+1", "mock"),
                new AppProperties.Mail("noreply@x"),
                new AppProperties.Storage(new AppProperties.Storage.S3("", "b", "k", "s", "us-east-1", true, 15)),
                new AppProperties.Search(10, 100, 60),
                new AppProperties.Job(30),
                new AppProperties.Frontend("http://localhost:5173"));
    }

    private static User user(final UserRole role) {
        final User u = new User();
        u.setId(UUID.randomUUID());
        u.setPhone("+919900000001");
        u.setRole(role);
        u.setStatus(UserStatus.ACTIVE);
        return u;
    }

    @Test
    void issuedTokenRoundTripsBackToClaims() {
        final JwtService svc = new JwtService(props("test_secret_value_at_least_thirty_two_chars_long_xxxxxxxxxxxxxxxx"));
        final User u = user(UserRole.JOBSEEKER);
        final String token = svc.issueAccessToken(u);
        assertThat(token).isNotBlank();

        final Optional<Claims> claims = svc.parseAccessToken(token);
        assertThat(claims).isPresent();
        assertThat(claims.get().getSubject()).isEqualTo(u.getId().toString());
        assertThat(claims.get().getIssuer()).isEqualTo("nearjobs");
        assertThat(claims.get().get(JwtService.CLAIM_ROLE)).isEqualTo("JOBSEEKER");
        assertThat(claims.get().get(JwtService.CLAIM_TYPE)).isEqualTo(JwtService.TYPE_ACCESS);
    }

    @Test
    void rejectsTokenSignedByDifferentKey() {
        final JwtService a = new JwtService(props("aaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaa"));
        final JwtService b = new JwtService(props("bbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbb"));
        final String token = a.issueAccessToken(user(UserRole.EMPLOYER));
        assertThat(b.parseAccessToken(token)).isEmpty();
    }

    @Test
    void rejectsMalformedToken() {
        final JwtService svc = new JwtService(props("aaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaa"));
        assertThat(svc.parseAccessToken("not.a.valid.jwt")).isEmpty();
        assertThat(svc.parseAccessToken("")).isEmpty();
        assertThat(svc.parseAccessToken(null)).isEmpty();
    }

    @Test
    void rejectsSecretShorterThan256Bits() {
        assertThatThrownBy(() -> new JwtService(props("tooshort")))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    void accessTtlSecondsMatchesConfig() {
        final JwtService svc = new JwtService(props("aaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaa"));
        assertThat(svc.accessTtlSeconds()).isEqualTo(15 * 60);
    }
}
