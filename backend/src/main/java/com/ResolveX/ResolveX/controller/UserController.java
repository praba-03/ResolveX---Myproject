
package com.ResolveX.ResolveX.controller;

import com.ResolveX.ResolveX.entity.User;
import com.ResolveX.ResolveX.entity.UserRole;
import com.ResolveX.ResolveX.repository.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.Optional;

@RestController
@RequestMapping("/api/users")
public class UserController {

    private final UserRepository userRepository;

    public UserController(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @GetMapping
    public List<User> getUsers() {
        return userRepository.findAll();
    }

    @PatchMapping("/{id}/status")
    @Transactional
    public ResponseEntity<?> updateUserStatus(
            @PathVariable Long id,
            @RequestBody Map<String, Boolean> request,
            Authentication authentication
    ) {

        if (request == null
                || !request.containsKey("enabled")
                || request.get("enabled") == null) {
            return ResponseEntity.badRequest()
                    .body(Map.of("message", "Enabled status is required"));
        }

        Optional<User> optionalUser = userRepository.findById(id);

        if (optionalUser.isEmpty()) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(Map.of("message", "User not found"));
        }

        User user = optionalUser.get();
        boolean newStatus = request.get("enabled");

        if (!newStatus) {

            if (user.getEmail().equalsIgnoreCase(authentication.getName())) {
                return ResponseEntity.status(HttpStatus.FORBIDDEN)
                        .body(Map.of("message", "You cannot disable your own account"));
            }

            if (user.getRole() == UserRole.ADMIN) {
                List<User> activeAdmins =
                        userRepository.findEnabledUsersByRoleForUpdate(UserRole.ADMIN);

                if (activeAdmins.size() <= 1) {
                    return ResponseEntity.status(HttpStatus.FORBIDDEN)
                            .body(Map.of("message",
                                    "Cannot disable the last active administrator"));
                }
            }
        }

        user.setEnabled(newStatus);

        User updatedUser = userRepository.save(user);

        return ResponseEntity.ok(updatedUser);
    }
}
