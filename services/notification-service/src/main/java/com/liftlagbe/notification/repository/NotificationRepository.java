package com.liftlagbe.notification.repository;

import com.liftlagbe.notification.domain.AppNotification;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface NotificationRepository extends JpaRepository<AppNotification, UUID> {
    List<AppNotification> findByRecipientUserIdOrderByCreatedAtDesc(UUID recipientUserId);

    List<AppNotification> findByRecipientUserIdAndReadFalseOrderByCreatedAtDesc(UUID recipientUserId);

    long countByRecipientUserIdAndReadFalse(UUID recipientUserId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select notification from AppNotification notification where notification.id = :notificationId")
    Optional<AppNotification> findByIdForUpdate(@Param("notificationId") UUID notificationId);
}
