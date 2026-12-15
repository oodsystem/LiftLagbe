package com.liftlagbe.notification;

import com.liftlagbe.notification.domain.AppNotification;
import com.liftlagbe.notification.domain.NotificationType;
import com.liftlagbe.notification.dto.CreateNotificationRequest;
import com.liftlagbe.notification.exception.NotificationException;
import com.liftlagbe.notification.repository.NotificationRepository;
import com.liftlagbe.notification.service.NotificationService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class NotificationServiceTest {
    @Mock
    private NotificationRepository notificationRepository;

    @Test
    void createsUnreadNotificationWithWorkflowType() {
        UUID recipientId = UUID.randomUUID();
        AppNotification stored = new AppNotification(
                recipientId,
                "Ride accepted",
                "A driver accepted your ride",
                NotificationType.RIDE_ACCEPTED
        );
        when(notificationRepository.save(any(AppNotification.class))).thenReturn(stored);

        NotificationService service = new NotificationService(notificationRepository);
        var response = service.create(new CreateNotificationRequest(
                recipientId,
                "Ride accepted",
                "A driver accepted your ride",
                NotificationType.RIDE_ACCEPTED
        ));

        assertThat(response.read()).isFalse();
        assertThat(response.type()).isEqualTo(NotificationType.RIDE_ACCEPTED);
        assertThat(response.recipientUserId()).isEqualTo(recipientId);
        verify(notificationRepository).save(any(AppNotification.class));
    }

    @Test
    void recipientCanMarkOwnNotificationRead() {
        UUID recipientId = UUID.randomUUID();
        UUID notificationId = UUID.randomUUID();
        AppNotification notification = new AppNotification(
                recipientId,
                "Payment successful",
                "Your payment was collected",
                NotificationType.PAYMENT_SUCCESSFUL
        );
        when(notificationRepository.findByIdForUpdate(notificationId))
                .thenReturn(Optional.of(notification));
        when(notificationRepository.save(any(AppNotification.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        NotificationService service = new NotificationService(notificationRepository);
        var response = service.markRead(recipientId, notificationId);

        assertThat(response.read()).isTrue();
    }

    @Test
    void anotherUserCannotMarkNotificationRead() {
        UUID ownerId = UUID.randomUUID();
        UUID otherId = UUID.randomUUID();
        UUID notificationId = UUID.randomUUID();
        AppNotification notification = new AppNotification(
                ownerId,
                "Ride completed",
                "The ride was completed",
                NotificationType.RIDE_COMPLETED
        );
        when(notificationRepository.findByIdForUpdate(notificationId))
                .thenReturn(Optional.of(notification));

        NotificationService service = new NotificationService(notificationRepository);

        assertThatThrownBy(() -> service.markRead(otherId, notificationId))
                .isInstanceOf(NotificationException.class)
                .hasMessageContaining("another user");
    }

    @Test
    void unreadCountUsesRecipientInbox() {
        UUID recipientId = UUID.randomUUID();
        when(notificationRepository.countByRecipientUserIdAndReadFalse(recipientId)).thenReturn(3L);

        NotificationService service = new NotificationService(notificationRepository);

        assertThat(service.unreadCount(recipientId)).isEqualTo(3L);
    }

    @Test
    void markAllReadUpdatesOnlyUnreadInboxItems() {
        UUID recipientId = UUID.randomUUID();
        AppNotification first = new AppNotification(
                recipientId,
                "Notification 1",
                "Message 1",
                NotificationType.RIDE_REQUEST_CREATED
        );
        AppNotification second = new AppNotification(
                recipientId,
                "Notification 2",
                "Message 2",
                NotificationType.SHARING_REQUEST_RECEIVED
        );
        when(notificationRepository.findByRecipientUserIdAndReadFalseOrderByCreatedAtDesc(recipientId))
                .thenReturn(List.of(first, second));

        NotificationService service = new NotificationService(notificationRepository);
        int updated = service.markAllRead(recipientId);

        assertThat(updated).isEqualTo(2);
        assertThat(first.isRead()).isTrue();
        assertThat(second.isRead()).isTrue();
    }
}
