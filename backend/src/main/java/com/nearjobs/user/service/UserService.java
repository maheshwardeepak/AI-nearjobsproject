package com.nearjobs.user.service;

import com.nearjobs.common.exception.ConflictException;
import com.nearjobs.common.exception.NotFoundException;
import com.nearjobs.user.domain.User;
import com.nearjobs.user.domain.UserStatus;
import com.nearjobs.user.dto.UpdateUserRequest;
import com.nearjobs.user.dto.UserResponse;
import com.nearjobs.user.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.util.UUID;

/**
 * Business logic for the current user's account.
 *
 * <p>The {@link #deleteSelf(UUID)} call performs <strong>soft deletion</strong>
 * (per GDPR/DPDP plan): the account is marked {@code DELETED} and the PII
 * fields are anonymised. The hard purge is handled by a scheduled job after
 * the retention window — that scheduler isn't shipped here, but the data
 * shape it expects is established now.
 */
@Service
public class UserService {

    private static final Logger LOG = LoggerFactory.getLogger(UserService.class);

    private final UserRepository users;

    public UserService(final UserRepository users) {
        this.users = users;
    }

    @Transactional(readOnly = true)
    public UserResponse me(final UUID userId) {
        return users.findById(userId).map(UserResponse::from)
                .orElseThrow(() -> new NotFoundException("User not found"));
    }

    @Transactional(readOnly = true)
    public UserResponse findById(final UUID userId) {
        return users.findById(userId)
                .filter(u -> u.getStatus() != UserStatus.DELETED)
                .map(UserResponse::publicProjectionOf)
                .orElseThrow(() -> new NotFoundException("User not found"));
    }

    @Transactional
    public UserResponse update(final UUID userId, final UpdateUserRequest req) {
        final User user = users.findById(userId)
                .orElseThrow(() -> new NotFoundException("User not found"));

        if (req.fullName() != null && !req.fullName().isBlank()) {
            user.setFullName(req.fullName().trim());
        }
        if (req.email() != null && !req.email().isBlank()) {
            final String normalised = req.email().trim().toLowerCase();
            if (!normalised.equalsIgnoreCase(user.getEmail())
                    && users.existsByEmail(normalised)) {
                throw new ConflictException("Email is already in use");
            }
            if (!normalised.equalsIgnoreCase(user.getEmail())) {
                user.setEmail(normalised);
                user.setEmailVerified(false);
            }
        }
        if (req.locale() != null && !req.locale().isBlank()) {
            user.setLocale(req.locale().trim());
        }
        return UserResponse.from(users.save(user));
    }

    @Transactional
    public void updateProfilePicture(final UUID userId, final String url) {
        final User user = users.findById(userId)
                .orElseThrow(() -> new NotFoundException("User not found"));
        user.setProfilePictureUrl(url);
        users.save(user);
    }

    /**
     * Soft-delete the calling user's account. PII fields are nulled and a
     * synthetic phone number is written so the unique-phone constraint
     * still holds for any future re-registration with the same number.
     */
    @Transactional
    public void deleteSelf(final UUID userId) {
        final User user = users.findById(userId)
                .orElseThrow(() -> new NotFoundException("User not found"));
        user.setStatus(UserStatus.DELETED);
        // Synthetic, unique value: keeps the unique constraint, preserves audit trail.
        user.setPhone("deleted:" + userId + ":" + OffsetDateTime.now().toEpochSecond());
        user.setEmail(null);
        user.setFullName(null);
        user.setProfilePictureUrl(null);
        user.setPasswordHash(null);
        users.save(user);
        LOG.info("Soft-deleted user id={}", userId);
    }
}
