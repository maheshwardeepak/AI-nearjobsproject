package com.nearjobs.admin.dto;

import com.nearjobs.user.domain.UserRole;
import com.nearjobs.user.domain.UserStatus;
import jakarta.validation.constraints.Size;

/**
 * Admin-facing user mutation payload. All fields are optional; a {@code null}
 * field means "leave unchanged". Returning to {@link UserStatus#DELETED} is
 * intentionally not allowed via this endpoint — that path is the user's own
 * soft-delete.
 */
public record AdminUserUpdate(
        UserStatus        status,
        UserRole          role,
        Boolean           phoneVerified,
        Boolean           emailVerified,
        @Size(max = 500)  String reason
) {}
