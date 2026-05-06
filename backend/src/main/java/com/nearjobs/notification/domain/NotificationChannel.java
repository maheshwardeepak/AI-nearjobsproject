package com.nearjobs.notification.domain;

/** Delivery channel for a notification. Mirrors {@code notification_channel}. */
public enum NotificationChannel {
    IN_APP,
    EMAIL,
    SMS,
    PUSH
}
