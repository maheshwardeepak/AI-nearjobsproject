package com.nearjobs.user.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.nearjobs.user.domain.User;
import com.nearjobs.user.domain.UserRole;
import com.nearjobs.user.domain.UserStatus;

import java.time.OffsetDateTime;
import java.util.UUID;

/** Public, redacted view of a user. Excludes password hash and notification prefs. */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record UserResponse(
        UUID            id,
        String          phone,
        String          email,
        String          fullName,
        UserRole        role,
        UserStatus      status,
        boolean         phoneVerified,
        boolean         emailVerified,
        String          profilePictureUrl,
        String          locale,
        OffsetDateTime  createdAt,
        OffsetDateTime  lastLoginAt
) {
    public static UserResponse from(final User u) {
        return new UserResponse(
                u.getId(),
                u.getPhone(),
                u.getEmail(),
                u.getFullName(),
                u.getRole(),
                u.getStatus(),
                u.isPhoneVerified(),
                u.isEmailVerified(),
                u.getProfilePictureUrl(),
                u.getLocale(),
                u.getCreatedAt(),
                u.getLastLoginAt()
        );
    }

    /**
     * Redacted view used for {@code GET /users/{id}} when the requester is
     * <em>not</em> the user themselves. Phone, email and last-login are
     * stripped because they are private contact details.
     */
    public static UserResponse publicProjectionOf(final User u) {
        return new UserResponse(
                u.getId(),
                null,
                null,
                u.getFullName(),
                u.getRole(),
                u.getStatus(),
                u.isPhoneVerified(),
                u.isEmailVerified(),
                u.getProfilePictureUrl(),
                u.getLocale(),
                u.getCreatedAt(),
                null
        );
    }
}
