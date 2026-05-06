package com.nearjobs.notification.dto;

import com.nearjobs.notification.domain.Notification;
import com.nearjobs.notification.domain.NotificationChannel;
import com.nearjobs.notification.domain.NotificationType;

import java.time.OffsetDateTime;
import java.util.Map;
import java.util.UUID;

public record NotificationResponse(
        UUID                  id,
        NotificationType      type,
        String                title,
        String                body,
        Map<String, Object>   payload,
        NotificationChannel   channel,
        boolean               delivered,
        OffsetDateTime        readAt,
        OffsetDateTime        createdAt
) {
    public static NotificationResponse from(final Notification n) {
        return new NotificationResponse(
                n.getId(),
                n.getType(),
                n.getTitle(),
                n.getBody(),
                n.getPayload() == null ? Map.of() : Map.copyOf(n.getPayload()),
                n.getChannel(),
                n.isDelivered(),
                n.getReadAt(),
                n.getCreatedAt()
        );
    }
}
