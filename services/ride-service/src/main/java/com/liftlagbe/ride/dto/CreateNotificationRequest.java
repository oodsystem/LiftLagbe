package com.liftlagbe.ride.dto;

import java.util.UUID;

public record CreateNotificationRequest(
        UUID recipientUserId,
        String title,
        String message,
        String type
) {
}
