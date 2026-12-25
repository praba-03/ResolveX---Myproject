package com.ResolveX.ResolveX.controller;

import com.ResolveX.ResolveX.dto.CommentRequest;
import com.ResolveX.ResolveX.dto.CommentResponse;
import com.ResolveX.ResolveX.entity.Incident;
import com.ResolveX.ResolveX.entity.IncidentComment;
import com.ResolveX.ResolveX.entity.User;
import com.ResolveX.ResolveX.repository.IncidentCommentRepository;
import com.ResolveX.ResolveX.repository.IncidentRepository;
import com.ResolveX.ResolveX.repository.UserRepository;
import com.ResolveX.ResolveX.service.IncidentAccessService;
import com.ResolveX.ResolveX.service.IncidentActivityService;
import com.ResolveX.ResolveX.service.NotificationService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/incidents/{incidentId}/comments")
public class IncidentCommentController {

    private static final int MAX_COMMENT_LENGTH = 4000;

    private final IncidentRepository incidentRepository;
    private final IncidentCommentRepository commentRepository;
    private final UserRepository userRepository;
    private final IncidentAccessService accessService;
    private final IncidentActivityService activityService;
    private final NotificationService notificationService;

    public IncidentCommentController(
            IncidentRepository incidentRepository,
            IncidentCommentRepository commentRepository,
            UserRepository userRepository,
            IncidentAccessService accessService,
            IncidentActivityService activityService,
            NotificationService notificationService
    ) {
        this.incidentRepository = incidentRepository;
        this.commentRepository = commentRepository;
        this.userRepository = userRepository;
        this.accessService = accessService;
        this.activityService = activityService;
        this.notificationService = notificationService;
    }

    @GetMapping
    public ResponseEntity<?> getComments(
            @PathVariable Long incidentId,
            Authentication authentication
    ) {
        var incidentOptional = incidentRepository.findById(incidentId);
        if (incidentOptional.isEmpty()) {
            return ResponseEntity.notFound().build();
        }

        Incident incident = incidentOptional.get();
        if (!accessService.canAccessIncident(incident, authentication)) {
            return forbidden("You do not have permission.");
        }

        boolean includeInternal = accessService.canViewInternalNotes(incident, authentication);
        List<IncidentComment> comments = includeInternal
                ? commentRepository.findByIncident_IdOrderByCreatedAtAscIdAsc(incidentId)
                : commentRepository.findByIncident_IdAndInternalFalseOrderByCreatedAtAscIdAsc(incidentId);

        return ResponseEntity.ok(comments.stream().map(CommentResponse::from).toList());
    }

    @PostMapping
    public ResponseEntity<?> addComment(
            @PathVariable Long incidentId,
            @RequestBody(required = false) CommentRequest request,
            Authentication authentication
    ) {
        var incidentOptional = incidentRepository.findById(incidentId);
        if (incidentOptional.isEmpty()) {
            return ResponseEntity.notFound().build();
        }

        Incident incident = incidentOptional.get();
        if (!accessService.canAccessIncident(incident, authentication)) {
            return forbidden("You do not have permission.");
        }

        if (request == null || request.body() == null || request.body().trim().isEmpty()) {
            return ResponseEntity.badRequest()
                    .body(Map.of("message", "Comment body is required."));
        }

        String trimmedBody = request.body().trim();
        if (trimmedBody.length() > MAX_COMMENT_LENGTH) {
            return ResponseEntity.badRequest()
                    .body(Map.of("message", "Comment body must not exceed 4000 characters."));
        }

        boolean isInternal = Boolean.TRUE.equals(request.internal());
        if (isInternal && !accessService.canViewInternalNotes(incident, authentication)) {
            return forbidden("Only administrators and assigned technicians can add internal notes.");
        }

        User author = userRepository.findByEmail(authentication.getName())
                .orElseThrow(() -> new IllegalStateException("Authenticated user does not exist."));

        IncidentComment savedComment = commentRepository.saveAndFlush(
                new IncidentComment(incident, author, trimmedBody, isInternal)
        );

        Map<String, Object> metadata = new LinkedHashMap<>();
        metadata.put("commentId", savedComment.getId());
        metadata.put("internal", isInternal);

        activityService.record(
                incident,
                author,
                isInternal
                        ? IncidentActivityService.TYPE_INTERNAL_COMMENT_ADDED
                        : IncidentActivityService.TYPE_COMMENT_ADDED,
                isInternal
                        ? author.getName() + " added an internal note"
                        : author.getName() + " added a comment",
                metadata
        );

        List<User> recipients = new ArrayList<>();
        if (!isInternal) {
            recipients.add(incident.getOwner());
        }
        notificationService.findTechnicianUser(incident.getTechnician()).ifPresent(recipients::add);
        recipients.addAll(notificationService.getEnabledAdmins());

        String title = isInternal
                ? "Internal note on INC-" + incident.getId()
                : "New comment on INC-" + incident.getId();
        String message = isInternal
                ? author.getName() + " added an internal note on \"" + incident.getTitle() + "\"."
                : author.getName() + " commented on \"" + incident.getTitle() + "\".";
        String type = isInternal ? "INTERNAL_COMMENT_ADDED" : "COMMENT_ADDED";
        String dedupePrefix = "incident:" + incident.getId()
                + (isInternal ? ":internal-comment:" : ":comment:")
                + savedComment.getId();

        notificationService.notifyUsers(
                recipients,
                author,
                incident,
                type,
                title,
                message,
                dedupePrefix
        );

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(CommentResponse.from(savedComment));
    }

    private ResponseEntity<?> forbidden(String message) {
        return ResponseEntity.status(HttpStatus.FORBIDDEN)
                .body(Map.of("message", message));
    }
}
