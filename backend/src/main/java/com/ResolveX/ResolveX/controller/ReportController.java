package com.ResolveX.ResolveX.controller;

import com.ResolveX.ResolveX.entity.Incident;
import com.ResolveX.ResolveX.repository.IncidentRepository;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDateTime;
import java.util.List;

@RestController
@RequestMapping("/api/reports")
public class ReportController {

    private final IncidentRepository incidentRepository;

    public ReportController(IncidentRepository incidentRepository) {
        this.incidentRepository = incidentRepository;
    }

    @GetMapping("/advanced")
    public ResponseEntity<?> advanced(
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String priority,
            @RequestParam(required = false) String category,
            @RequestParam(required = false) Long technicianId,
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
            LocalDateTime updatedFrom,
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
            LocalDateTime updatedTo
    ) {
        if (updatedFrom != null && updatedTo != null && updatedFrom.isAfter(updatedTo)) {
            return ResponseEntity.badRequest().build();
        }

        List<Incident> incidents = incidentRepository.findAll().stream()
                .filter(incident -> matches(status, incident.getStatus()))
                .filter(incident -> matches(priority, incident.getPriority()))
                .filter(incident -> matches(category, incident.getCategory()))
                .filter(incident -> technicianId == null
                        || (incident.getTechnician() != null
                        && technicianId.equals(incident.getTechnician().getId())))
                .filter(incident -> updatedFrom == null
                        || (incident.getUpdatedAt() != null
                        && !incident.getUpdatedAt().isBefore(updatedFrom)))
                .filter(incident -> updatedTo == null
                        || (incident.getUpdatedAt() != null
                        && !incident.getUpdatedAt().isAfter(updatedTo)))
                .sorted((left, right) -> right.getId().compareTo(left.getId()))
                .toList();

        return ResponseEntity.ok(incidents);
    }

    private boolean matches(String filter, String value) {
        return filter == null || filter.isBlank()
                || (value != null && value.equalsIgnoreCase(filter));
    }
}
