package com.nearjobs.notification.domain;

import java.util.EnumSet;
import java.util.Set;

/** Domain event class for a notification. Mirrors the {@code notification_type} Postgres enum. */
public enum NotificationType {
    APPLICATION_RECEIVED,
    APPLICATION_STATUS_CHANGED,
    JOB_MATCH,
    JOB_APPROVED,
    JOB_REJECTED,
    ACCOUNT_VERIFIED,
    SYSTEM;

    /**
     * Whether this event class is important enough to fan out via SMS, given
     * SMS is metered and intrusive. Conservative defaults: only the actionable
     * status-change events ride the SMS rail.
     */
    private static final Set<NotificationType> SMS_WORTHY = EnumSet.of(
            APPLICATION_STATUS_CHANGED, JOB_APPROVED, JOB_REJECTED, ACCOUNT_VERIFIED);

    public boolean smsWorthy() { return SMS_WORTHY.contains(this); }
}
