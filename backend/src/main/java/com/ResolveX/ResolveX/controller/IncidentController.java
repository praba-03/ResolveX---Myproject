
package com.ResolveX.ResolveX.controller;

import com.ResolveX.ResolveX.entity.Incident;
import com.ResolveX.ResolveX.entity.Technician;
import com.ResolveX.ResolveX.entity.User;
import com.ResolveX.ResolveX.config.PriorityCatalog;
import com.ResolveX.ResolveX.repository.IncidentActivityRepository;
import com.ResolveX.ResolveX.repository.IncidentCommentRepository;
import com.ResolveX.ResolveX.repository.IncidentRepository;
import com.ResolveX.ResolveX.repository.NotificationRepository;
import com.ResolveX.ResolveX.repository.TechnicianRepository;
import com.ResolveX.ResolveX.repository.UserRepository;
import com.ResolveX.ResolveX.service.IncidentAccessService;
import com.ResolveX.ResolveX.service.IncidentActivityService;
import com.ResolveX.ResolveX.service.NotificationService;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

@RestController
@RequestMapping("/api/incidents")
public class IncidentController {

    private final IncidentRepository incidentRepository;
    private final TechnicianRepository technicianRepository;
    private final UserRepository userRepository;
    private final IncidentCommentRepository commentRepository;
    private final IncidentActivityRepository activityRepository;
    private final NotificationRepository notificationRepository;
    private final IncidentAccessService accessService;
    private final IncidentActivityService activityService;
    private final NotificationService notificationService;

    private static final Set<String> VALID_STATUSES = Set.of(
            "OPEN",
            "ASSIGNED",
            "IN_PROGRESS",
            "RESOLVED",
            "CLOSED"
    );

    public IncidentController(
            IncidentRepository incidentRepository,
            TechnicianRepository technicianRepository,
            UserRepository userRepository,
            IncidentCommentRepository commentRepository,
            IncidentActivityRepository activityRepository,
            NotificationRepository notificationRepository,
            IncidentAccessService accessService,
            IncidentActivityService activityService,
            NotificationService notificationService
    ) {
        this.incidentRepository = incidentRepository;
        this.technicianRepository = technicianRepository;
        this.userRepository = userRepository;
        this.commentRepository = commentRepository;
        this.activityRepository = activityRepository;
        this.notificationRepository = notificationRepository;
        this.accessService = accessService;
        this.activityService = activityService;
        this.notificationService = notificationService;
    }

    @PostMapping
    public ResponseEntity<?> createIncident(
            @RequestBody IncidentRequest request,
            Authentication authentication
    ) {
        if (!request.isValid() || !PriorityCatalog.isValid(request.priority())) {
            return ResponseEntity.badRequest().build();
        }

        User actor = getAuthenticatedUser(authentication);
        Incident incident = new Incident(
                request.title(),
                request.description(),
                "OPEN",
                request.priority(),
                request.category()
        );
        incident.setOwner(actor);

        Incident saved = incidentRepository.saveAndFlush(incident);

        Map<String, Object> metadata = new LinkedHashMap<>();
        metadata.put("status", saved.getStatus());
        metadata.put("priority", saved.getPriority());
        metadata.put("category", saved.getCategory());
        activityService.record(
                saved,
                actor,
                IncidentActivityService.TYPE_INCIDENT_CREATED,
                actor.getName() + " created incident INC-" + saved.getId(),
                metadata
        );

        notificationService.notifyUsers(
                notificationService.getEnabledAdmins(),
                actor,
                saved,
                "INCIDENT_CREATED",
                "New incident INC-" + saved.getId(),
                actor.getName() + " created \"" + saved.getTitle() + "\" (" + saved.getPriority() + ").",
                "incident:" + saved.getId() + ":created"
        );

        return ResponseEntity.status(HttpStatus.CREATED).body(saved);
    }

    @GetMapping
    public ResponseEntity<?> getAllIncidents(Authentication authentication) {
        if (hasRole(authentication, "ADMIN")) {
            return ResponseEntity.ok(incidentRepository.findAll());
        }
        if (hasRole(authentication, "USER")) {
            return ResponseEntity.ok(
                    incidentRepository.findByOwner_Email(authentication.getName())
            );
        }
        if (hasRole(authentication, "TECHNICIAN")) {
            return ResponseEntity.ok(
                    incidentRepository.findByTechnician_Email(authentication.getName())
            );
        }
        return forbidden();
    }

    @GetMapping("/{id}")
    public ResponseEntity<?> getIncidentById(
            @PathVariable Long id,
            Authentication authentication
    ) {
        var incidentOptional = incidentRepository.findById(id);
        if (incidentOptional.isEmpty()) {
            return ResponseEntity.notFound().build();
        }

        Incident incident = incidentOptional.get();
        if (!canAccessIncident(incident, authentication)) {
            return forbidden();
        }
        return ResponseEntity.ok(incident);
    }

    @PutMapping("/{id}")
    public ResponseEntity<?> updateIncident(
            @PathVariable Long id,
            @RequestBody IncidentRequest request,
            Authentication authentication
    ) {
        if (!request.isValid() || !PriorityCatalog.isValid(request.priority())) {
            return ResponseEntity.badRequest().build();
        }

        return incidentRepository.findById(id)
                .map(existingIncident -> {
                    if (!canManageIncident(existingIncident, authentication)) {
                        return forbidden();
                    }
                    String oldTitle = existingIncident.getTitle();
                    String oldDescription = existingIncident.getDescription();
                    String oldPriority = existingIncident.getPriority();
                    String oldCategory = existingIncident.getCategory();

                    existingIncident.setTitle(request.title());
                    existingIncident.setDescription(request.description());
                    existingIncident.setPriority(request.priority());
                    existingIncident.setCategory(request.category());

                    Incident saved = incidentRepository.saveAndFlush(existingIncident);

                    List<String> changedFields = new ArrayList<>();
                    if (!java.util.Objects.equals(oldTitle, saved.getTitle())) {
                        changedFields.add("title");
                    }
                    if (!java.util.Objects.equals(oldDescription, saved.getDescription())) {
                        changedFields.add("description");
                    }
                    if (!java.util.Objects.equals(oldPriority, saved.getPriority())) {
                        changedFields.add("priority");
                    }
                    if (!java.util.Objects.equals(oldCategory, saved.getCategory())) {
                        changedFields.add("category");
                    }

                    if (!changedFields.isEmpty()) {
                        User actor = getAuthenticatedUser(authentication);
                        Map<String, Object> metadata = new LinkedHashMap<>();
                        metadata.put("changedFields", String.join(",", changedFields));
                        if (!java.util.Objects.equals(oldPriority, saved.getPriority())) {
                            metadata.put("oldPriority", oldPriority);
                            metadata.put("newPriority", saved.getPriority());
                        }
                        if (!java.util.Objects.equals(oldCategory, saved.getCategory())) {
                            metadata.put("oldCategory", oldCategory);
                            metadata.put("newCategory", saved.getCategory());
                        }
                        activityService.record(
                                saved,
                                actor,
                                IncidentActivityService.TYPE_INCIDENT_UPDATED,
                                actor.getName() + " updated " + String.join(", ", changedFields),
                                metadata
                        );

                        String changeHash = shortHash(
                                saved.getTitle() + "|" + saved.getDescription()
                                        + "|" + saved.getPriority() + "|" + saved.getCategory()
                        );
                        List<User> recipients = new ArrayList<>();
                        recipients.add(saved.getOwner());
                        notificationService.findTechnicianUser(saved.getTechnician()).ifPresent(recipients::add);
                        recipients.addAll(notificationService.getEnabledAdmins());

                        notificationService.notifyUsers(
                                recipients,
                                actor,
                                saved,
                                "INCIDENT_UPDATED",
                                "Incident INC-" + saved.getId() + " updated",
                                actor.getName() + " updated " + String.join(", ", changedFields)
                                        + " on \"" + saved.getTitle() + "\".",
                                "incident:" + saved.getId() + ":updated:" + changeHash
                        );
                    }

                    return ResponseEntity.ok(saved);
                })
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    @PatchMapping("/{id}/assign")
    public ResponseEntity<?> assignTechnician(
            @PathVariable Long id,
            @RequestBody AssignmentRequest request,
            Authentication authentication
    ) {
        if (request.technicianId() == null) {
            return ResponseEntity.badRequest()
                    .body(Map.of("message", "Technician ID is required."));
        }

        var incidentOptional = incidentRepository.findById(id);

        if (incidentOptional.isEmpty()) {
            return ResponseEntity.notFound().build();
        }

        Incident incident = incidentOptional.get();
        if (!hasRole(authentication, "ADMIN")) {
            return forbidden();
        }

        if (!"OPEN".equals(incident.getStatus())
                && !"ASSIGNED".equals(incident.getStatus())) {
            return ResponseEntity.badRequest()
                    .body(Map.of("message",
                            "Technician cannot be assigned to this incident status."));
        }

        var technicianOptional =
                technicianRepository.findById(request.technicianId());

        if (technicianOptional.isEmpty()) {
            return ResponseEntity.badRequest()
                    .body(Map.of("message", "Technician not found."));
        }

        Technician technician = technicianOptional.get();

        if (!technician.isAvailable()) {
            return ResponseEntity.badRequest()
                    .body(Map.of("message", "Technician is not available."));
        }

        Technician previousTechnician = incident.getTechnician();
        if (previousTechnician != null
                && technician.getId().equals(previousTechnician.getId())
                && "ASSIGNED".equals(incident.getStatus())) {
            return ResponseEntity.ok(incident);
        }

        incident.setTechnician(technician);
        incident.setStatus("ASSIGNED");

        Incident saved = incidentRepository.saveAndFlush(incident);
        User actor = getAuthenticatedUser(authentication);

        Map<String, Object> metadata = new LinkedHashMap<>();
        metadata.put("previousTechnician", previousTechnician != null ? previousTechnician.getName() : null);
        metadata.put("technicianId", technician.getId());
        metadata.put("technicianName", technician.getName());
        metadata.put("status", saved.getStatus());

        activityService.record(
                saved,
                actor,
                IncidentActivityService.TYPE_INCIDENT_ASSIGNED,
                "Assigned to " + technician.getName() + " by " + actor.getName(),
                metadata
        );

        List<User> recipients = new ArrayList<>();
        recipients.add(saved.getOwner());
        notificationService.findTechnicianUser(technician).ifPresent(recipients::add);

        notificationService.notifyUsers(
                recipients,
                actor,
                saved,
                "INCIDENT_ASSIGNED",
                "Incident INC-" + saved.getId() + " assigned",
                "Incident \"" + saved.getTitle() + "\" was assigned to " + technician.getName() + ".",
                "incident:" + saved.getId() + ":assigned:t:" + technician.getId()
        );

        return ResponseEntity.ok(saved);
    }

    @PatchMapping("/{id}/status")
    public ResponseEntity<?> updateIncidentStatus(
            @PathVariable Long id,
            @RequestBody StatusRequest request,
            Authentication authentication
    ) {
        if (request.status() == null ||
                !VALID_STATUSES.contains(request.status())) {
            return ResponseEntity.badRequest()
                    .body(Map.of("message", "Invalid incident status."));
        }

        return incidentRepository.findById(id)
                .map(existingIncident -> {
                    if (!canUpdateStatus(existingIncident, authentication)) {
                        return forbidden();
                    }
                    String currentStatus = existingIncident.getStatus();
                    String newStatus = request.status();

                    if (currentStatus.equals(newStatus)) {
                        return ResponseEntity.ok(existingIncident);
                    }

                    boolean validTransition = switch (currentStatus) {
                        case "OPEN" -> newStatus.equals("ASSIGNED");
                        case "ASSIGNED" -> newStatus.equals("IN_PROGRESS");
                        case "IN_PROGRESS" -> newStatus.equals("RESOLVED");
                        case "RESOLVED" -> newStatus.equals("CLOSED");
                        default -> false;
                    };

                    if (!validTransition) {
                        return ResponseEntity.badRequest()
                                .body(Map.of(
                                        "message",
                                        "Invalid status transition from "
                                                + currentStatus + " to " + newStatus
                                ));
                    }

                    existingIncident.setStatus(newStatus);

                    Incident saved = incidentRepository.saveAndFlush(existingIncident);
                    User actor = getAuthenticatedUser(authentication);

                    Map<String, Object> metadata = new LinkedHashMap<>();
                    metadata.put("oldStatus", currentStatus);
                    metadata.put("newStatus", newStatus);

                    activityService.record(
                            saved,
                            actor,
                            IncidentActivityService.TYPE_INCIDENT_STATUS_CHANGED,
                            "Status changed from " + currentStatus + " to " + newStatus,
                            metadata
                    );

                    List<User> recipients = new ArrayList<>();
                    recipients.add(saved.getOwner());
                    notificationService.findTechnicianUser(saved.getTechnician()).ifPresent(recipients::add);
                    recipients.addAll(notificationService.getEnabledAdmins());

                    notificationService.notifyUsers(
                            recipients,
                            actor,
                            saved,
                            "INCIDENT_STATUS_CHANGED",
                            "Incident INC-" + saved.getId() + " status updated",
                            "Status changed from " + currentStatus + " to " + newStatus
                                    + " on \"" + saved.getTitle() + "\".",
                            "incident:" + saved.getId() + ":status:" + currentStatus + ":" + newStatus
                    );

                    return ResponseEntity.ok(saved);
                })
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    @DeleteMapping("/{id}")
    @Transactional
    public ResponseEntity<?> deleteIncident(
            @PathVariable Long id,
            Authentication authentication
    ) {
        return incidentRepository.findById(id)
                .map(existingIncident -> {
                    if (!canManageIncident(existingIncident, authentication)) {
                        return forbidden();
                    }
                    if (commentRepository.existsByIncident_Id(id)
                            || activityRepository.existsByIncident_Id(id)) {
                        return ResponseEntity.status(HttpStatus.CONFLICT)
                                .body(Map.of(
                                        "message",
                                        "Cannot delete incident because it has comments or activity history."
                                ));
                    }
                    notificationRepository.detachIncident(id);
                    incidentRepository.delete(existingIncident);
                    return ResponseEntity.noContent().<Void>build();
                })
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    private User getAuthenticatedUser(Authentication authentication) {
        return userRepository.findByEmail(authentication.getName())
                .orElseThrow(() -> new IllegalStateException(
                        "Authenticated user does not exist."));
    }

    private boolean canAccessIncident(
            Incident incident,
            Authentication authentication
    ) {
        return accessService.canAccessIncident(incident, authentication);
    }

    private boolean canManageIncident(
            Incident incident,
            Authentication authentication
    ) {
        return hasRole(authentication, "ADMIN")
                || (hasRole(authentication, "USER")
                && incident.getOwner() != null
                && authentication.getName().equals(
                        incident.getOwner().getEmail()));
    }

    private boolean canUpdateStatus(
            Incident incident,
            Authentication authentication
    ) {
        return hasRole(authentication, "ADMIN")
                || (hasRole(authentication, "TECHNICIAN")
                && incident.getTechnician() != null
                && authentication.getName().equals(
                        incident.getTechnician().getEmail()));
    }

    private boolean hasRole(Authentication authentication, String role) {
        return accessService.hasRole(authentication, role);
    }

    private String shortHash(String input) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(input.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hash, 0, 8);
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256 algorithm unavailable.", exception);
        }
    }

    private ResponseEntity<?> forbidden() {
        return ResponseEntity.status(HttpStatus.FORBIDDEN)
                .body(Map.of("message", "You do not have permission."));
    }

    private record IncidentRequest(
            String title,
            String description,
            String priority,
            String category
    ) {
        private boolean isValid() {
            return hasText(title)
                    && hasText(description)
                    && hasText(priority)
                    && hasText(category);
        }

        private boolean hasText(String value) {
            return value != null && !value.trim().isEmpty();
        }
    }

    private record StatusRequest(String status) {
    }

    private record AssignmentRequest(Long technicianId) {
    }
}
