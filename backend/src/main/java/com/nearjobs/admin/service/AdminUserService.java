package com.nearjobs.admin.service;

import com.nearjobs.admin.dto.AdminUserUpdate;
import com.nearjobs.common.audit.AuditService;
import com.nearjobs.common.exception.BadRequestException;
import com.nearjobs.common.exception.NotFoundException;
import com.nearjobs.notification.domain.NotificationType;
import com.nearjobs.notification.service.NotificationService;
import com.nearjobs.notification.service.NotificationService.NotificationDraft;
import com.nearjobs.user.domain.User;
import com.nearjobs.user.domain.UserRole;
import com.nearjobs.user.domain.UserStatus;
import com.nearjobs.user.dto.UserResponse;
import com.nearjobs.user.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Admin operations on user accounts: list/search, suspend/reactivate, change
 * role (e.g. promoting a vetted user to ADMIN), force-verify phone/email.
 *
 * <p>Every mutation writes an audit log entry capturing the diff and a
 * free-form {@code reason} string the admin must supply for non-trivial
 * actions (suspend, role change). We intentionally do NOT support hard
 * deletion via this service — that path is the user's own soft-delete with
 * a follow-up retention purge.
 */
@Service
public class AdminUserService {

    private static final Logger LOG = LoggerFactory.getLogger(AdminUserService.class);

    private final UserRepository users;
    private final AuditService audit;
    private final NotificationService notifications;

    public AdminUserService(final UserRepository users,
                            final AuditService audit,
                            final NotificationService notifications) {
        this.users = users;
        this.audit = audit;
        this.notifications = notifications;
    }

    @Transactional(readOnly = true)
    public Page<UserResponse> list(final UserRole role, final UserStatus status,
                                   final String query, final int page, final int size) {
        final Pageable pageable = PageRequest.of(Math.max(0, page),
                Math.min(Math.max(1, size), 100),
                Sort.by(Sort.Direction.DESC, "createdAt"));
        final Page<User> result;
        if (query != null && !query.isBlank()) {
            result = users.search(query.trim(), pageable);
        } else if (role != null) {
            result = users.findByRole(role, pageable);
        } else if (status != null) {
            result = users.findByStatus(status, pageable);
        } else {
            result = users.findAll(pageable);
        }
        return result.map(UserResponse::from);
    }

    @Transactional(readOnly = true)
    public UserResponse byId(final UUID id) {
        return users.findById(id).map(UserResponse::from)
                .orElseThrow(() -> new NotFoundException("User not found"));
    }

    @Transactional
    public UserResponse update(final UUID id, final AdminUserUpdate req) {
        final User user = users.findById(id)
                .orElseThrow(() -> new NotFoundException("User not found"));

        final Map<String, Object> changes = new LinkedHashMap<>();

        if (req.status() != null && req.status() != user.getStatus()) {
            if (req.status() == UserStatus.DELETED) {
                throw new BadRequestException("Use the user's own delete endpoint for soft-delete");
            }
            changes.put("status", Map.of("from", user.getStatus().name(), "to", req.status().name()));
            user.setStatus(req.status());
        }
        if (req.role() != null && req.role() != user.getRole()) {
            changes.put("role", Map.of("from", user.getRole().name(), "to", req.role().name()));
            user.setRole(req.role());
        }
        if (req.phoneVerified() != null && req.phoneVerified() != user.isPhoneVerified()) {
            changes.put("phoneVerified", Map.of("from", user.isPhoneVerified(), "to", req.phoneVerified()));
            user.setPhoneVerified(req.phoneVerified());
        }
        if (req.emailVerified() != null && req.emailVerified() != user.isEmailVerified()) {
            changes.put("emailVerified", Map.of("from", user.isEmailVerified(), "to", req.emailVerified()));
            user.setEmailVerified(req.emailVerified());
        }
        if (changes.isEmpty()) {
            // Nothing to do: don't write audit, don't notify.
            return UserResponse.from(user);
        }
        if (req.reason() != null) {
            final HashMap<String, Object> withReason = new HashMap<>(changes);
            withReason.put("reason", req.reason());
            changes.clear();
            changes.putAll(withReason);
        }

        final User saved = users.save(user);
        audit.record("admin.user.update", "user", saved.getId(), changes);
        LOG.info("Admin updated user {}: {}", saved.getId(), changes.keySet());

        // Notify the user about consequential changes.
        if (changes.containsKey("status")) {
            notifications.publish(new NotificationDraft(
                    saved.getId(),
                    NotificationType.SYSTEM,
                    "Account status changed: " + saved.getStatus().name(),
                    "Your NearJobs account is now " + saved.getStatus().name()
                            + (req.reason() != null ? " — " + req.reason() : ""),
                    Map.of("status", saved.getStatus().name())));
        }
        if (changes.containsKey("phoneVerified") || changes.containsKey("emailVerified")) {
            notifications.publish(new NotificationDraft(
                    saved.getId(),
                    NotificationType.ACCOUNT_VERIFIED,
                    "Account verification updated",
                    "Your verification status has been updated by an administrator.",
                    Map.of()));
        }
        return UserResponse.from(saved);
    }
}
