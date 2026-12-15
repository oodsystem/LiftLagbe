package com.liftlagbe.notification.dto;

import com.liftlagbe.notification.domain.NotificationType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.UUID;

public record CreateNotificationRequest(
        @NotNull UUID recipientUserId,
        @NotBlank @Size(max = 200) String title,
        @NotBlank @Size(max = 1000) String message,
        @NotNull NotificationType type
) {
}
