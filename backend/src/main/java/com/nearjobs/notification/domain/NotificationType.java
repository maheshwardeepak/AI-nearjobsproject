package com.nearjobs.notification.domain;

/** Domain event class for a notification. Mirrors the {@code notification_type} Postgres enum. */
public enum NotificationType {
    APPLICATION_RECEIVED,
    APPLICATION_STATUS_CHANGED,
    JOB_MATCH,
    JOB_APPROVED,
    JOB_REJECTED,
    ACCOUNT_VERIFIED,
    SYSTEM
}
