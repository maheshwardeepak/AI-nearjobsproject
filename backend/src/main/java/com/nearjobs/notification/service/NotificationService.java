package com.nearjobs.notification.service;

import com.nearjobs.auth.email.EmailSender;
import com.nearjobs.auth.sms.SmsSender;
import com.nearjobs.common.exception.NotFoundException;
import com.nearjobs.notification.domain.Notification;
import com.nearjobs.notification.domain.NotificationChannel;
import com.nearjobs.notification.domain.NotificationType;
import com.nearjobs.notification.dto.NotificationResponse;
import com.nearjobs.notification.repository.NotificationRepository;
import com.nearjobs.user.domain.User;
import com.nearjobs.user.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Notification orchestration.
 *
 * <p>Read paths are synchronous (list / unread-count / mark-read).
 * <strong>Write paths are async</strong> — {@link #publish(NotificationDraft)}
 * runs on the {@code notificationExecutor} pool so callers like
 * {@code ApplicationService} aren't blocked by SMTP/SMS round-trips. The
 * persisted row is created in a fresh transaction so a notification failure
 * never rolls back the originating business action.
 *
 * <p>Per-user channel preferences (stored in {@code users.notification_prefs}
 * JSONB) gate fan-out: an event is dispatched on a channel only when the
 * user has opted in.
 */
@Service
public class NotificationService {

    private static final Logger LOG = LoggerFactory.getLogger(NotificationService.class);

    private final NotificationRepository notifications;
    private final UserRepository users;
    private final SmsSender sms;
    private final EmailSender email;

    public NotificationService(final NotificationRepository notifications,
                               final UserRepository users,
                               final SmsSender sms,
                               final EmailSender email) {
        this.notifications = notifications;
        this.users         = users;
        this.sms           = sms;
        this.email         = email;
    }

    // ====================================================================
    // Reads
    // ====================================================================
    @Transactional(readOnly = true)
    public Page<NotificationResponse> list(final UUID userId, final boolean onlyUnread,
                                           final int page, final int size) {
        final var pageable = PageRequest.of(page, Math.min(size, 100),
                Sort.by(Sort.Direction.DESC, "createdAt"));
        final Page<Notification> result = onlyUnread
                ? notifications.findByUserIdAndReadAtIsNullOrderByCreatedAtDesc(userId, pageable)
                : notifications.findByUserIdOrderByCreatedAtDesc(userId, pageable);
        return result.map(NotificationResponse::from);
    }

    @Transactional(readOnly = true)
    public long unreadCount(final UUID userId) {
        return notifications.countByUserIdAndReadAtIsNull(userId);
    }

    @Transactional
    public void markRead(final UUID userId, final UUID notificationId) {
        final int updated = notifications.markRead(notificationId, userId, OffsetDateTime.now());
        if (updated == 0) {
            // Either the notification doesn't exist, isn't owned, or is already read.
            // Distinguish "not found" (the genuine 404) from "already read" (no-op).
            final boolean exists = notifications.findById(notificationId)
                    .map(n -> n.getUser() != null && n.getUser().getId().equals(userId))
                    .orElse(false);
            if (!exists) throw new NotFoundException("Notification not found");
        }
    }

    @Transactional
    public int markAllRead(final UUID userId) {
        return notifications.markAllRead(userId, OffsetDateTime.now());
    }

    // ====================================================================
    // Writes (async fan-out)
    // ====================================================================
    /**
     * Persist an in-app notification and (asynchronously) dispatch on the
     * email/SMS channels per the user's prefs. Always writes in a new
     * transaction so the caller's business txn isn't entangled.
     */
    @Async("notificationExecutor")
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void publish(final NotificationDraft draft) {
        try {
            final User user = users.findById(draft.userId()).orElse(null);
            if (user == null) {
                LOG.warn("Skip notification: user {} not found", draft.userId());
                return;
            }

            final Map<String, Object> prefs = user.getNotificationPrefs() == null
                    ? Map.of() : user.getNotificationPrefs();

            // 1. Always write the in-app row (clients query it via /notifications).
            if (boolPref(prefs, "in_app", true)) {
                persist(user, draft, NotificationChannel.IN_APP, /*delivered*/ true);
            }

            // 2. Optional email fan-out
            if (user.getEmail() != null && !user.getEmail().isBlank() && boolPref(prefs, "email", true)) {
                try {
                    email.send(user.getEmail(), draft.title(), draft.bodyOrTitle());
                    persist(user, draft, NotificationChannel.EMAIL, true);
                } catch (final Exception e) {
                    LOG.warn("Email channel failed for user {}: {}", user.getId(), e.getMessage());
                    persist(user, draft, NotificationChannel.EMAIL, false);
                }
            }

            // 3. Optional SMS fan-out — only for high-signal events
            if (user.getPhone() != null && !user.getPhone().isBlank()
                    && boolPref(prefs, "sms", true)
                    && draft.type().smsWorthy()) {
                try {
                    sms.send(user.getPhone(), draft.bodyOrTitle());
                    persist(user, draft, NotificationChannel.SMS, true);
                } catch (final Exception e) {
                    LOG.warn("SMS channel failed for user {}: {}", user.getId(), e.getMessage());
                    persist(user, draft, NotificationChannel.SMS, false);
                }
            }
        } catch (final Exception e) {
            // Last-resort guard — async tasks must never propagate unchecked
            // exceptions out of the executor.
            LOG.error("Notification publish failed for user {}: {}", draft.userId(), e.getMessage(), e);
        }
    }

    private void persist(final User user, final NotificationDraft draft,
                         final NotificationChannel channel, final boolean delivered) {
        final Notification n = new Notification();
        n.setUser(user);
        n.setType(draft.type());
        n.setTitle(draft.title());
        n.setBody(draft.body());
        n.setChannel(channel);
        n.setDelivered(delivered);
        n.setPayload(draft.payload() == null ? new HashMap<>() : new HashMap<>(draft.payload()));
        notifications.save(n);
    }

    private static boolean boolPref(final Map<String, Object> prefs, final String key, final boolean def) {
        final Object v = prefs.get(key);
        if (v == null) return def;
        if (v instanceof Boolean b) return b;
        return Boolean.parseBoolean(String.valueOf(v));
    }

    /**
     * Imperative draft passed to {@link #publish(NotificationDraft)}. Using a
     * record (instead of overloads) keeps the call site self-documenting.
     */
    public record NotificationDraft(
            UUID                   userId,
            NotificationType       type,
            String                 title,
            String                 body,
            Map<String, Object>    payload
    ) {
        public String bodyOrTitle() {
            return (body != null && !body.isBlank()) ? body : title;
        }
    }
}
