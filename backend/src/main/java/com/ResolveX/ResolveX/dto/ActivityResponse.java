package com.ResolveX.ResolveX.dto;

import com.ResolveX.ResolveX.entity.IncidentActivity;

import java.time.LocalDateTime;

public record ActivityResponse(
        Long id,
        Long incidentId,
        Long actorId,
        String actorName,
        String actorRole,
        String activityType,
        String message,
        String metadataJson,
        LocalDateTime createdAt
) {
    public static ActivityResponse from(IncidentActivity activity) {
        return new ActivityResponse(
                activity.getId(),
                activity.getIncident().getId(),
                activity.getActor() != null ? activity.getActor().getId() : null,
                activity.getActor() != null ? activity.getActor().getName() : "System",
                activity.getActor() != null ? activity.getActor().getRole().name() : null,
                activity.getActivityType(),
                activity.getMessage(),
                activity.getMetadataJson(),
                activity.getCreatedAt()
        );
    }
}
