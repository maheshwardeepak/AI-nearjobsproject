package com.nearjobs.auth.otp;

import com.nearjobs.auth.domain.OtpPurpose;
import com.nearjobs.auth.domain.OtpToken;
import com.nearjobs.auth.email.EmailSender;
import com.nearjobs.auth.repository.OtpTokenRepository;
import com.nearjobs.auth.sms.SmsSender;
import com.nearjobs.common.config.AppProperties;
import com.nearjobs.common.exception.BadRequestException;
import com.nearjobs.common.exception.RateLimitExceededException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.Duration;
import java.time.OffsetDateTime;
import java.util.concurrent.TimeUnit;

/**
 * OTP issuance and verification.
 *
 * <p>Storage strategy:
 * <ul>
 *     <li><strong>Live token</strong> — BCrypt hash kept in Redis under
 *         {@code otp:<purpose>:<target>} with TTL = {@code otp.ttl-minutes}.</li>
 *     <li><strong>Audit row</strong> — written to {@code otp_tokens} on every
 *         issuance. The row records attempts and consumption so abuse is
 *         traceable beyond Redis TTL.</li>
 * </ul>
 *
 * <p>Rate limit: at most {@code otp.send-rate-per-hour} OTPs per
 * (target, purpose) per rolling hour.
 */
@Service
public class OtpService {

    private static final Logger LOG = LoggerFactory.getLogger(OtpService.class);

    private static final SecureRandom RNG = new SecureRandom();

    private static final String OTP_KEY_PREFIX  = "otp:";          // otp:<purpose>:<target>
    private static final String ATTEMPTS_PREFIX = "otp:attempts:"; // attempts counter

    private final StringRedisTemplate redis;
    private final OtpTokenRepository tokens;
    private final SmsSender sms;
    private final EmailSender email;
    private final PasswordEncoder encoder;
    private final AppProperties.Otp cfg;

    public OtpService(final StringRedisTemplate redis,
                      final OtpTokenRepository tokens,
                      final SmsSender sms,
                      final EmailSender email,
                      final PasswordEncoder encoder,
                      final AppProperties props) {
        this.redis   = redis;
        this.tokens  = tokens;
        this.sms     = sms;
        this.email   = email;
        this.encoder = encoder;
        this.cfg     = props.otp();
    }

    // ====================================================================
    // Issue
    // ====================================================================
    @Transactional
    public IssuedOtp issue(final String phone,
                           final String emailAddress,
                           final OtpPurpose purpose,
                           final String ipAddress) {

        final String target = (phone != null && !phone.isBlank()) ? phone : emailAddress;
        if (target == null || target.isBlank()) {
            throw new BadRequestException("Either phone or email is required");
        }

        enforceRateLimit(phone, emailAddress, purpose);

        final String code     = generateCode();
        final String codeHash = encoder.encode(code);
        final String key      = redisKey(purpose, target);
        final Duration ttl    = Duration.ofMinutes(cfg.ttlMinutes());

        redis.opsForValue().set(key, codeHash, ttl);
        redis.delete(ATTEMPTS_PREFIX + key);

        // Audit row
        final OtpToken row = new OtpToken();
        row.setPhone(phone);
        row.setEmail(emailAddress);
        row.setPurpose(purpose);
        row.setCodeHash(codeHash);
        row.setMaxAttempts(cfg.maxAttempts());
        row.setExpiresAt(OffsetDateTime.now().plus(ttl));
        row.setIpAddress(ipAddress);
        tokens.save(row);

        deliver(phone, emailAddress, purpose, code);

        return new IssuedOtp(target, ttl.toSeconds(), cfg.maxAttempts());
    }

    // ====================================================================
    // Verify
    // ====================================================================
    public boolean verify(final String phone,
                          final String emailAddress,
                          final String code,
                          final OtpPurpose purpose) {
        final String target = (phone != null && !phone.isBlank()) ? phone : emailAddress;
        if (target == null || target.isBlank() || code == null || code.isBlank()) return false;

        final String key = redisKey(purpose, target);
        final String hash = redis.opsForValue().get(key);
        if (hash == null) {
            LOG.debug("OTP verify: no live token for {}", key);
            return false;
        }

        final String attemptsKey = ATTEMPTS_PREFIX + key;
        final Long attempts = redis.opsForValue().increment(attemptsKey);
        redis.expire(attemptsKey, cfg.ttlMinutes(), TimeUnit.MINUTES);

        if (attempts != null && attempts > cfg.maxAttempts()) {
            redis.delete(key);
            redis.delete(attemptsKey);
            throw new RateLimitExceededException("Too many OTP attempts; request a new code");
        }

        if (!encoder.matches(code, hash)) {
            return false;
        }
        redis.delete(key);
        redis.delete(attemptsKey);
        return true;
    }

    // ====================================================================
    // Helpers
    // ====================================================================
    private void enforceRateLimit(final String phone, final String emailAddress, final OtpPurpose purpose) {
        final OffsetDateTime since = OffsetDateTime.now().minusHours(1);
        final long recent = (phone != null && !phone.isBlank())
                ? tokens.countByPhoneAndPurposeAndCreatedAtAfter(phone, purpose, since)
                : tokens.countByEmailAndPurposeAndCreatedAtAfter(emailAddress, purpose, since);
        if (recent >= cfg.sendRatePerHour()) {
            throw new RateLimitExceededException(
                    "Too many OTP requests. Try again later.");
        }
    }

    private void deliver(final String phone, final String emailAddress,
                         final OtpPurpose purpose, final String code) {
        final String message = "Your NearJobs verification code is " + code +
                ". It expires in " + cfg.ttlMinutes() + " minutes.";
        if (phone != null && !phone.isBlank()) {
            sms.send(phone, message);
        } else {
            email.send(emailAddress,
                    "NearJobs verification code (" + purpose.name() + ")",
                    message);
        }
    }

    private static String redisKey(final OtpPurpose purpose, final String target) {
        return OTP_KEY_PREFIX + purpose.name() + ":" + target;
    }

    private String generateCode() {
        final int length = cfg.length();
        final int max = (int) Math.pow(10, length);
        final int n   = RNG.nextInt(max);
        return String.format("%0" + length + "d", n);
    }

    /** Result returned to the caller of {@link #issue}. */
    public record IssuedOtp(String target, long expiresInSeconds, int maxAttempts) {}
}
