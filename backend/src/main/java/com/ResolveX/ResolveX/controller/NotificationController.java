package com.ResolveX.ResolveX.controller;

import com.ResolveX.ResolveX.dto.NotificationResponse;
import com.ResolveX.ResolveX.entity.Notification;
import com.ResolveX.ResolveX.repository.NotificationRepository;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/notifications")
public class NotificationController {

    private final NotificationRepository notificationRepository;

    public NotificationController(NotificationRepository notificationRepository) {
        this.notificationRepository = notificationRepository;
    }

    @GetMapping
    public List<NotificationResponse> getNotifications(
            @RequestParam(defaultValue = "false") boolean unreadOnly,
            Authentication authentication
    ) {
        String email = authentication.getName();
        List<Notification> notifications = unreadOnly
                ? notificationRepository.findByRecipient_EmailAndReadAtIsNullOrderByCreatedAtDescIdDesc(email)
                : notificationRepository.findByRecipient_EmailOrderByCreatedAtDescIdDesc(email);

        return notifications.stream().map(NotificationResponse::from).toList();
    }

    @GetMapping("/unread-count")
    public Map<String, Long> getUnreadCount(Authentication authentication) {
        long count = notificationRepository.countByRecipient_EmailAndReadAtIsNull(
                authentication.getName()
        );
        return Map.of("unreadCount", count);
    }

    @PatchMapping("/{id}/read")
    public ResponseEntity<?> markRead(
            @PathVariable Long id,
            Authentication authentication
    ) {
        var notificationOptional = notificationRepository.findById(id);
        if (notificationOptional.isEmpty()) {
            return ResponseEntity.notFound().build();
        }

        Notification notification = notificationOptional.get();
        if (!notification.getRecipient().getEmail().equals(authentication.getName())) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(Map.of("message", "You do not have permission."));
        }

        if (notification.getReadAt() == null) {
            notification.setReadAt(LocalDateTime.now());
            notification = notificationRepository.saveAndFlush(notification);
        }

        return ResponseEntity.ok(NotificationResponse.from(notification));
    }

    @PatchMapping("/read-all")
    @Transactional
    public Map<String, Integer> markAllRead(Authentication authentication) {
        int updated = notificationRepository.markAllReadByRecipientEmail(
                authentication.getName(),
                LocalDateTime.now()
        );
        return Map.of("updatedCount", updated);
    }
}
