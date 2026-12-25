
package com.ResolveX.ResolveX.controller;

import com.ResolveX.ResolveX.entity.Technician;
import com.ResolveX.ResolveX.entity.User;
import com.ResolveX.ResolveX.entity.UserRole;
import com.ResolveX.ResolveX.repository.TechnicianRepository;
import com.ResolveX.ResolveX.repository.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/technicians")
@CrossOrigin(origins = "http://localhost:5173")
public class TechnicianController {

    private final TechnicianRepository technicianRepository;
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public TechnicianController(
            TechnicianRepository technicianRepository,
            UserRepository userRepository,
            PasswordEncoder passwordEncoder
    ) {
        this.technicianRepository = technicianRepository;
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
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

    @PostMapping("/{id}/account")
    public ResponseEntity<?> createTechnicianAccount(
            @PathVariable Long id,
            @RequestBody TechnicianAccountRequest request
    ) {
        var technicianOptional = technicianRepository.findById(id);
        if (technicianOptional.isEmpty()) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(Map.of("message", "Technician not found."));
        }

        if (request == null
                || request.password() == null
                || request.password().isBlank()) {
            return ResponseEntity.badRequest()
                    .body(Map.of("message", "Initial password is required."));
        }

        Technician technician = technicianOptional.get();
        if (userRepository.existsByEmail(technician.getEmail())) {
            return ResponseEntity.status(HttpStatus.CONFLICT)
                    .body(Map.of("message",
                            "A login account already exists for this email."));
        }

        User account = new User(
                technician.getName(),
                technician.getEmail(),
                passwordEncoder.encode(request.password()),
                UserRole.TECHNICIAN
        );
        userRepository.save(account);

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(Map.of("message", "Technician login account created."));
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

    record TechnicianAccountRequest(String password) {
    }
}
