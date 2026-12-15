package com.liftlagbe.notification.controller;

import com.liftlagbe.notification.dto.CreateNotificationRequest;
import com.liftlagbe.notification.dto.NotificationResponse;
import com.liftlagbe.notification.service.NotificationService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/notifications")
public class NotificationController {
    private final NotificationService notificationService;

    public NotificationController(NotificationService notificationService) {
        this.notificationService = notificationService;
    }

    @GetMapping("/health")
    public ResponseEntity<Map<String, String>> health() {
        return ResponseEntity.ok(Map.of("status", "UP"));
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN') or hasRole('DRIVER') or hasRole('PASSENGER')")
    public ResponseEntity<NotificationResponse> create(
            @Valid @RequestBody CreateNotificationRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(notificationService.create(request));
    }

    @GetMapping
    public ResponseEntity<List<NotificationResponse>> list(Authentication authentication) {
        return ResponseEntity.ok(notificationService.listForRecipient(userId(authentication)));
    }

    @GetMapping("/unread")
    public ResponseEntity<List<NotificationResponse>> unread(Authentication authentication) {
        return ResponseEntity.ok(notificationService.listUnreadForRecipient(userId(authentication)));
    }

    @GetMapping("/unread/count")
    public ResponseEntity<Map<String, Long>> unreadCount(Authentication authentication) {
        long count = notificationService.unreadCount(userId(authentication));
        return ResponseEntity.ok(Map.of("count", count));
    }

    @PatchMapping("/{notificationId}/read")
    public ResponseEntity<NotificationResponse> markRead(
            @PathVariable UUID notificationId,
            Authentication authentication
    ) {
        return ResponseEntity.ok(notificationService.markRead(
                userId(authentication),
                notificationId
        ));
    }

    @PatchMapping("/read-all")
    public ResponseEntity<Map<String, Integer>> markAllRead(Authentication authentication) {
        int count = notificationService.markAllRead(userId(authentication));
        return ResponseEntity.ok(Map.of("count", count));
    }

    private UUID userId(Authentication authentication) {
        if (authentication.getPrincipal() instanceof UUID principal) {
            return principal;
        }
        return UUID.fromString(authentication.getName());
    }
}
