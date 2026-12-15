package com.liftlagbe.notification.service;

import com.liftlagbe.notification.domain.AppNotification;
import com.liftlagbe.notification.dto.CreateNotificationRequest;
import com.liftlagbe.notification.dto.NotificationResponse;
import com.liftlagbe.notification.exception.NotificationException;
import com.liftlagbe.notification.repository.NotificationRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
public class NotificationService {
    private final NotificationRepository notificationRepository;

    public NotificationService(NotificationRepository notificationRepository) {
        this.notificationRepository = notificationRepository;
    }

    @Transactional
    public NotificationResponse create(CreateNotificationRequest request) {
        AppNotification notification = new AppNotification(
                request.recipientUserId(),
                request.title().trim(),
                request.message().trim(),
                request.type()
        );
        return toResponse(notificationRepository.save(notification));
    }

    @Transactional(readOnly = true)
    public List<NotificationResponse> listForRecipient(UUID recipientUserId) {
        return notificationRepository.findByRecipientUserIdOrderByCreatedAtDesc(recipientUserId)
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<NotificationResponse> listUnreadForRecipient(UUID recipientUserId) {
        return notificationRepository.findByRecipientUserIdAndReadFalseOrderByCreatedAtDesc(recipientUserId)
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public long unreadCount(UUID recipientUserId) {
        return notificationRepository.countByRecipientUserIdAndReadFalse(recipientUserId);
    }

    @Transactional
    public NotificationResponse markRead(UUID recipientUserId, UUID notificationId) {
        AppNotification notification = notificationRepository.findByIdForUpdate(notificationId)
                .orElseThrow(() -> new NotificationException(
                        HttpStatus.NOT_FOUND,
                        "Notification not found"
                ));
        if (!notification.getRecipientUserId().equals(recipientUserId)) {
            throw new NotificationException(
                    HttpStatus.FORBIDDEN,
                    "Notification belongs to another user"
            );
        }
        notification.setRead(true);
        return toResponse(notificationRepository.save(notification));
    }

    @Transactional
    public int markAllRead(UUID recipientUserId) {
        List<AppNotification> notifications =
                notificationRepository.findByRecipientUserIdAndReadFalseOrderByCreatedAtDesc(recipientUserId);
        notifications.forEach(notification -> notification.setRead(true));
        notificationRepository.saveAll(notifications);
        return notifications.size();
    }

    private NotificationResponse toResponse(AppNotification notification) {
        return new NotificationResponse(
                notification.getId(),
                notification.getRecipientUserId(),
                notification.getTitle(),
                notification.getMessage(),
                notification.getType(),
                notification.isRead(),
                notification.getCreatedAt()
        );
    }
}
