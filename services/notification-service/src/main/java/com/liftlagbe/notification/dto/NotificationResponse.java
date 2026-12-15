package com.liftlagbe.notification.dto;

import com.liftlagbe.notification.domain.NotificationType;

import java.time.Instant;
import java.util.UUID;

public record NotificationResponse(
        UUID id,
        UUID recipientUserId,
        String title,
        String message,
        NotificationType type,
        boolean read,
        Instant createdAt
) {
}
