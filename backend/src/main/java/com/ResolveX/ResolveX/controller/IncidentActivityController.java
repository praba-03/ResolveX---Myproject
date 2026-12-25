package com.ResolveX.ResolveX.controller;

import com.ResolveX.ResolveX.dto.ActivityResponse;
import com.ResolveX.ResolveX.entity.Incident;
import com.ResolveX.ResolveX.repository.IncidentRepository;
import com.ResolveX.ResolveX.service.IncidentAccessService;
import com.ResolveX.ResolveX.service.IncidentActivityService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/incidents/{incidentId}/activity")
public class IncidentActivityController {

    private final IncidentRepository incidentRepository;
    private final IncidentAccessService accessService;
    private final IncidentActivityService activityService;

    public IncidentActivityController(
            IncidentRepository incidentRepository,
            IncidentAccessService accessService,
            IncidentActivityService activityService
    ) {
        this.incidentRepository = incidentRepository;
        this.accessService = accessService;
        this.activityService = activityService;
    }

    @GetMapping
    public ResponseEntity<?> getActivity(
            @PathVariable Long incidentId,
            Authentication authentication
    ) {
        var incidentOptional = incidentRepository.findById(incidentId);
        if (incidentOptional.isEmpty()) {
            return ResponseEntity.notFound().build();
        }

        Incident incident = incidentOptional.get();
        if (!accessService.canAccessIncident(incident, authentication)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(Map.of("message", "You do not have permission."));
        }

        boolean includeInternal = accessService.canViewInternalNotes(incident, authentication);
        return ResponseEntity.ok(
                activityService.getTimeline(incidentId, includeInternal).stream()
                        .map(ActivityResponse::from)
                        .toList()
        );
    }
}
