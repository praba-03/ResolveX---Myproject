
package com.ResolveX.ResolveX.controller;

import com.ResolveX.ResolveX.entity.Incident;
import com.ResolveX.ResolveX.entity.Technician;
import com.ResolveX.ResolveX.entity.User;
import com.ResolveX.ResolveX.repository.IncidentRepository;
import com.ResolveX.ResolveX.repository.TechnicianRepository;
import com.ResolveX.ResolveX.repository.UserRepository;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.Set;

@RestController
@RequestMapping("/api/incidents")
public class IncidentController {

    private final IncidentRepository incidentRepository;
    private final TechnicianRepository technicianRepository;
    private final UserRepository userRepository;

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
            UserRepository userRepository
    ) {
        this.incidentRepository = incidentRepository;
        this.technicianRepository = technicianRepository;
        this.userRepository = userRepository;
    }

    @PostMapping
    public ResponseEntity<?> createIncident(
            @RequestBody IncidentRequest request,
            Authentication authentication
    ) {
        if (!request.isValid()) {
            return ResponseEntity.badRequest().build();
        }

        Incident incident = new Incident(
                request.title(),
                request.description(),
                "OPEN",
                request.priority(),
                request.category()
        );
        incident.setOwner(getAuthenticatedUser(authentication));

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(incidentRepository.save(incident));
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
        if (!request.isValid()) {
            return ResponseEntity.badRequest().build();
        }

        return incidentRepository.findById(id)
                .map(existingIncident -> {
                    if (!canManageIncident(existingIncident, authentication)) {
                        return forbidden();
                    }
                    existingIncident.setTitle(request.title());
                    existingIncident.setDescription(request.description());
                    existingIncident.setPriority(request.priority());
                    existingIncident.setCategory(request.category());

                    return ResponseEntity.ok(
                            incidentRepository.save(existingIncident)
                    );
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

        incident.setTechnician(technician);
        incident.setStatus("ASSIGNED");

        return ResponseEntity.ok(incidentRepository.save(incident));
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

                    return ResponseEntity.ok(
                            incidentRepository.save(existingIncident)
                    );
                })
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<?> deleteIncident(
            @PathVariable Long id,
            Authentication authentication
    ) {
        return incidentRepository.findById(id)
                .map(existingIncident -> {
                    if (!canManageIncident(existingIncident, authentication)) {
                        return forbidden();
                    }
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
        if (hasRole(authentication, "ADMIN")) {
            return true;
        }
        if (hasRole(authentication, "USER")) {
            return incident.getOwner() != null
                    && authentication.getName().equals(
                            incident.getOwner().getEmail());
        }
        if (hasRole(authentication, "TECHNICIAN")) {
            return incident.getTechnician() != null
                    && authentication.getName().equals(
                            incident.getTechnician().getEmail());
        }
        return false;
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
        return authentication.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .anyMatch(authority -> authority.equals("ROLE_" + role));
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
