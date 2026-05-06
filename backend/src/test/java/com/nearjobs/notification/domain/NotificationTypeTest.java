package com.nearjobs.notification.domain;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class NotificationTypeTest {

    @Test
    void smsWorthyEventsAreLimitedToHighSignalKinds() {
        assertThat(NotificationType.APPLICATION_STATUS_CHANGED.smsWorthy()).isTrue();
        assertThat(NotificationType.JOB_APPROVED.smsWorthy()).isTrue();
        assertThat(NotificationType.JOB_REJECTED.smsWorthy()).isTrue();
        assertThat(NotificationType.ACCOUNT_VERIFIED.smsWorthy()).isTrue();

        assertThat(NotificationType.APPLICATION_RECEIVED.smsWorthy()).isFalse();
        assertThat(NotificationType.JOB_MATCH.smsWorthy()).isFalse();
        assertThat(NotificationType.SYSTEM.smsWorthy()).isFalse();
    }
}
