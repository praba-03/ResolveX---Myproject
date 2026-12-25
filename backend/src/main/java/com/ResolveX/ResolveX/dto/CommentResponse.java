package com.ResolveX.ResolveX.dto;

import com.ResolveX.ResolveX.entity.IncidentComment;

import java.time.LocalDateTime;

public record CommentResponse(
        Long id,
        Long incidentId,
        Long authorId,
        String authorName,
        String authorRole,
        String body,
        boolean internal,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {
    public static CommentResponse from(IncidentComment comment) {
        return new CommentResponse(
                comment.getId(),
                comment.getIncident().getId(),
                comment.getAuthor().getId(),
                comment.getAuthor().getName(),
                comment.getAuthor().getRole().name(),
                comment.getBody(),
                comment.isInternal(),
                comment.getCreatedAt(),
                comment.getUpdatedAt()
        );
    }
}
