package com.ResolveX.ResolveX.dto;

import com.ResolveX.ResolveX.entity.Notification;

import java.time.LocalDateTime;

public record NotificationResponse(
        Long id,
        Long incidentId,
        String type,
        String title,
        String message,
        boolean read,
        LocalDateTime readAt,
        LocalDateTime createdAt
) {
    public static NotificationResponse from(Notification notification) {
        return new NotificationResponse(
                notification.getId(),
                notification.getIncident() != null ? notification.getIncident().getId() : null,
                notification.getType(),
                notification.getTitle(),
                notification.getMessage(),
                notification.getReadAt() != null,
                notification.getReadAt(),
                notification.getCreatedAt()
        );
    }
}
