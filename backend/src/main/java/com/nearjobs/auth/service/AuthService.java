package com.nearjobs.auth.service;

import com.nearjobs.auth.domain.OtpPurpose;
import com.nearjobs.auth.dto.AuthTokens;
import com.nearjobs.auth.dto.LoginRequest;
import com.nearjobs.auth.dto.OtpRequest;
import com.nearjobs.auth.dto.OtpVerify;
import com.nearjobs.auth.dto.RegisterRequest;
import com.nearjobs.auth.jwt.JwtService;
import com.nearjobs.auth.otp.OtpService;
import com.nearjobs.common.exception.BadRequestException;
import com.nearjobs.common.exception.ConflictException;
import com.nearjobs.common.exception.NotFoundException;
import com.nearjobs.common.exception.UnauthorizedException;
import com.nearjobs.user.domain.EmployerProfile;
import com.nearjobs.user.domain.JobseekerProfile;
import com.nearjobs.user.domain.User;
import com.nearjobs.user.domain.UserRole;
import com.nearjobs.user.domain.UserStatus;
import com.nearjobs.user.dto.UserResponse;
import com.nearjobs.user.repository.EmployerProfileRepository;
import com.nearjobs.user.repository.JobseekerProfileRepository;
import com.nearjobs.user.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.util.Optional;
import java.util.UUID;

/**
 * Top-level orchestration for OTP / register / login / refresh / logout.
 *
 * <p>Account-creation rule: an OTP {@code REGISTER} verification creates the
 * user iff none exists; a {@code LOGIN} verification refuses to create a new
 * user, requiring an explicit register call first. This prevents accidental
 * silent account creation when a phone number is mistyped.
 */
@Service
public class AuthService {

    private static final Logger LOG = LoggerFactory.getLogger(AuthService.class);

    private final UserRepository users;
    private final JobseekerProfileRepository jobseekerProfiles;
    private final EmployerProfileRepository employerProfiles;
    private final OtpService otp;
    private final JwtService jwt;
    private final RefreshTokenService refreshTokens;
    private final PasswordEncoder passwordEncoder;

    public AuthService(final UserRepository users,
                       final JobseekerProfileRepository jobseekerProfiles,
                       final EmployerProfileRepository employerProfiles,
                       final OtpService otp,
                       final JwtService jwt,
                       final RefreshTokenService refreshTokens,
                       final PasswordEncoder passwordEncoder) {
        this.users = users;
        this.jobseekerProfiles = jobseekerProfiles;
        this.employerProfiles = employerProfiles;
        this.otp = otp;
        this.jwt = jwt;
        this.refreshTokens = refreshTokens;
        this.passwordEncoder = passwordEncoder;
    }

    // ============================================================
    // OTP request
    // ============================================================
    public OtpService.IssuedOtp requestOtp(final OtpRequest req, final String ip) {
        final String phone = nullIfBlank(req.phone());
        final String email = nullIfBlank(req.email());

        // For LOGIN, refuse if no user exists. For REGISTER, refuse if one already does.
        switch (req.purpose()) {
            case LOGIN -> {
                final boolean exists = (phone != null ? users.existsByPhone(phone)
                                       : users.existsByEmail(email));
                if (!exists) {
                    throw new NotFoundException("No NearJobs account is registered with this contact");
                }
            }
            case REGISTER -> {
                final boolean exists = (phone != null ? users.existsByPhone(phone)
                                       : users.existsByEmail(email));
                if (exists) {
                    throw new ConflictException("An account with this contact already exists; sign in instead");
                }
            }
            case VERIFY_EMAIL, VERIFY_PHONE, RESET_PASSWORD -> { /* OK */ }
        }
        return otp.issue(phone, email, req.purpose(), ip);
    }

    // ============================================================
    // OTP verify
    // ============================================================
    @Transactional
    public AuthTokens verifyOtp(final OtpVerify req, final String deviceInfo, final String ip) {
        final String phone = nullIfBlank(req.phone());
        final String email = nullIfBlank(req.email());

        if (!otp.verify(phone, email, req.code(), req.purpose())) {
            throw new UnauthorizedException("Invalid or expired OTP");
        }

        final OtpPurpose purpose = req.purpose();
        if (purpose == OtpPurpose.REGISTER) {
            // Caller must follow up with /auth/register; verifyOtp(REGISTER) issues a
            // short-lived signal token in the form of a phone-verified User stub.
            // To keep semantics simple we treat REGISTER+verify as: create user with
            // role=JOBSEEKER if no role hint is supplied, then sign in.
            final User user = users.findByPhone(phone == null ? "" : phone)
                    .or(() -> email == null ? Optional.empty() : users.findByEmail(email))
                    .orElseGet(() -> createUser(phone, email, null, UserRole.JOBSEEKER, null));
            return signIn(user, deviceInfo, ip, /*verifiedByOtp=*/ true);
        }

        // LOGIN / VERIFY_PHONE / VERIFY_EMAIL → user must exist.
        final User user = (phone != null ? users.findByPhone(phone) : users.findByEmail(email))
                .orElseThrow(() -> new UnauthorizedException("No matching account"));
        if (!user.isActive()) throw new UnauthorizedException("Account is not active");
        if (purpose == OtpPurpose.VERIFY_PHONE) user.setPhoneVerified(true);
        if (purpose == OtpPurpose.VERIFY_EMAIL) user.setEmailVerified(true);
        return signIn(user, deviceInfo, ip, true);
    }

    // ============================================================
    // Register
    // ============================================================
    @Transactional
    public AuthTokens register(final RegisterRequest req, final String deviceInfo, final String ip) {
        if (users.existsByPhone(req.phone())) {
            throw new ConflictException("An account with this phone already exists");
        }
        if (req.email() != null && !req.email().isBlank() && users.existsByEmail(req.email())) {
            throw new ConflictException("An account with this email already exists");
        }
        if (req.role() == UserRole.ADMIN) {
            throw new BadRequestException("Admin accounts cannot self-register");
        }
        final User user = createUser(req.phone(), req.email(), req.fullName(), req.role(),
                req.password() == null ? null : passwordEncoder.encode(req.password()));
        return signIn(user, deviceInfo, ip, false);
    }

    // ============================================================
    // Login (password fallback)
    // ============================================================
    @Transactional
    public AuthTokens login(final LoginRequest req, final String deviceInfo, final String ip) {
        final String phone = nullIfBlank(req.phone());
        final String email = nullIfBlank(req.email());
        final User user = (phone != null ? users.findByPhone(phone) : users.findByEmail(email))
                .orElseThrow(() -> new UnauthorizedException("Invalid credentials"));

        if (user.getPasswordHash() == null) {
            throw new UnauthorizedException("This account does not have a password — sign in via OTP");
        }
        if (!passwordEncoder.matches(req.password(), user.getPasswordHash())) {
            throw new UnauthorizedException("Invalid credentials");
        }
        if (!user.isActive()) {
            throw new UnauthorizedException("Account is not active");
        }
        return signIn(user, deviceInfo, ip, false);
    }

    // ============================================================
    // Refresh / logout
    // ============================================================
    @Transactional
    public AuthTokens refresh(final String refreshToken, final String deviceInfo, final String ip) {
        final var rotated = refreshTokens.rotate(refreshToken, deviceInfo, ip)
                .orElseThrow(() -> new UnauthorizedException("Invalid refresh token"));
        final User user = rotated.user();
        if (!user.isActive()) throw new UnauthorizedException("Account is not active");

        final String access = jwt.issueAccessToken(user);
        return new AuthTokens(access, rotated.token(), jwt.accessTtlSeconds(), UserResponse.from(user));
    }

    @Transactional
    public void logout(final String refreshToken) {
        if (refreshToken != null && !refreshToken.isBlank()) {
            refreshTokens.revoke(refreshToken);
        }
    }

    // ============================================================
    // Helpers
    // ============================================================
    private AuthTokens signIn(final User user, final String deviceInfo, final String ip,
                              final boolean verifiedByOtp) {
        if (verifiedByOtp) user.setPhoneVerified(true);
        user.recordLogin(OffsetDateTime.now());
        users.save(user);

        final String access = jwt.issueAccessToken(user);
        final var rt = refreshTokens.issue(user, deviceInfo, ip);
        return new AuthTokens(access, rt.token(), jwt.accessTtlSeconds(), UserResponse.from(user));
    }

    private User createUser(final String phone, final String email, final String fullName,
                            final UserRole role, final String passwordHash) {
        final User u = new User();
        u.setPhone(phone == null ? "+0000000000000" : phone);
        u.setEmail(email);
        u.setFullName(fullName);
        u.setRole(role);
        u.setStatus(UserStatus.ACTIVE);
        u.setPasswordHash(passwordHash);
        u.setNotificationPrefs(User.defaultNotificationPrefs());
        final User saved = users.save(u);
        // Auto-create the matching profile shell so subsequent profile reads succeed.
        if (role == UserRole.JOBSEEKER) {
            final JobseekerProfile p = new JobseekerProfile();
            p.setUser(saved);
            jobseekerProfiles.save(p);
        } else if (role == UserRole.EMPLOYER) {
            final EmployerProfile p = new EmployerProfile();
            p.setUser(saved);
            p.setCompanyName(fullName == null ? "Pending Company" : fullName);
            employerProfiles.save(p);
        }
        LOG.info("Created {} user id={} phone={}", role, saved.getId(), phone);
        return saved;
    }

    public UserResponse currentUserResponse(final UUID userId) {
        return users.findById(userId).map(UserResponse::from)
                .orElseThrow(() -> new NotFoundException("User not found"));
    }

    private static String nullIfBlank(final String s) {
        return (s == null || s.isBlank()) ? null : s;
    }
}
