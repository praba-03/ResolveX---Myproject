
package com.ResolveX.ResolveX.controller;

import com.ResolveX.ResolveX.entity.Technician;
import com.ResolveX.ResolveX.repository.TechnicianRepository;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/technicians")
@CrossOrigin(origins = "http://localhost:5173")
public class TechnicianController {

    private final TechnicianRepository technicianRepository;

    public TechnicianController(TechnicianRepository technicianRepository) {
        this.technicianRepository = technicianRepository;
    }

    @GetMapping
    public List<Technician> getAvailableTechnicians() {
        return technicianRepository.findByAvailableTrue();
    }

    @GetMapping("/team")
    public List<Technician> getTeamTechnicians() {
        return technicianRepository.findAll();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Technician createTechnician(@RequestBody Technician technician) {
        if (technician.getName() == null || technician.getName().isBlank()
                || technician.getEmail() == null || technician.getEmail().isBlank()) {
            throw new IllegalArgumentException("Technician name and email are required.");
        }

        if (technicianRepository.existsByEmail(technician.getEmail())) {
            throw new IllegalArgumentException("Technician email already exists.");
        }

        return technicianRepository.save(technician);
    }

    @PatchMapping("/{id}/availability")
    public ResponseEntity<?> updateAvailability(
            @PathVariable Long id,
            @RequestBody AvailabilityRequest request
    ) {
        if (request == null || request.available() == null) {
            return ResponseEntity.badRequest()
                    .body(Map.of("message", "Technician availability is required."));
        }

        return technicianRepository.findById(id)
                .map(technician -> {
                    technician.setAvailable(request.available());
                    return ResponseEntity.ok(technicianRepository.save(technician));
                })
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    record AvailabilityRequest(Boolean available) {
    }
}
