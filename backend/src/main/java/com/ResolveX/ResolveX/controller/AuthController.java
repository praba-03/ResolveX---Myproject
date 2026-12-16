package com.ResolveX.ResolveX.controller;

import com.ResolveX.ResolveX.dto.AuthResponse;
import com.ResolveX.ResolveX.dto.ErrorResponse;
import com.ResolveX.ResolveX.dto.LoginRequest;
import com.ResolveX.ResolveX.dto.RegisterRequest;
import com.ResolveX.ResolveX.dto.RegisterResponse;
import com.ResolveX.ResolveX.entity.User;
import com.ResolveX.ResolveX.entity.UserRole;
import com.ResolveX.ResolveX.repository.UserRepository;
import com.ResolveX.ResolveX.service.JwtService;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;

    public AuthController(
            UserRepository userRepository,
            PasswordEncoder passwordEncoder,
            AuthenticationManager authenticationManager,
            JwtService jwtService
    ) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.authenticationManager = authenticationManager;
        this.jwtService = jwtService;
    }

    @PostMapping("/register")
    public ResponseEntity<?> register(@RequestBody RegisterRequest request) {
        String name = normalize(request.name());
        String email = normalize(request.email());
        String password = request.password();

        if (name.isEmpty() || email.isEmpty() || !hasText(password)) {
            return badRequest("Name, email and password are required");
        }
        if (!isValidEmail(email)) {
            return badRequest("A valid email address is required");
        }
        if (userRepository.existsByEmail(email)) {
            return conflict("An account with this email already exists");
        }

        User user = new User(
                name,
                email,
                passwordEncoder.encode(password),
                UserRole.USER
        );

        try {
            User savedUser = userRepository.save(user);
            return ResponseEntity.status(HttpStatus.CREATED).body(
                    new RegisterResponse(
                            savedUser.getId(),
                            savedUser.getName(),
                            savedUser.getEmail(),
                            savedUser.getRole().name()
                    )
            );
        } catch (DataIntegrityViolationException exception) {
            return conflict("An account with this email already exists");
        }
    }

    @PostMapping("/login")
    public ResponseEntity<?> login(@RequestBody LoginRequest request) {
        String email = normalize(request.email());
        String password = request.password();

        if (email.isEmpty() || !hasText(password)) {
            return badRequest("Email and password are required");
        }

        try {
            authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(email, password)
            );
        } catch (AuthenticationException exception) {
            return unauthorized("Invalid email or password");
        }

        User user = userRepository.findByEmail(email)
                .orElseThrow();

        return ResponseEntity.ok(
                new AuthResponse(
                        jwtService.generateToken(user),
                        user.getId(),
                        user.getName(),
                        user.getEmail(),
                        user.getRole().name()
                )
        );
    }

    private ResponseEntity<ErrorResponse> badRequest(String message) {
        return ResponseEntity.badRequest().body(new ErrorResponse(message));
    }

    private ResponseEntity<ErrorResponse> conflict(String message) {
        return ResponseEntity.status(HttpStatus.CONFLICT)
                .body(new ErrorResponse(message));
    }

    private ResponseEntity<ErrorResponse> unauthorized(String message) {
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                .body(new ErrorResponse(message));
    }

    private String normalize(String value) {
        return value == null ? "" : value.trim();
    }

    private boolean hasText(String value) {
        return value != null && !value.trim().isEmpty();
    }

    private boolean isValidEmail(String email) {
        int atIndex = email.indexOf('@');
        return atIndex > 0
                && atIndex < email.length() - 1
                && email.indexOf('@', atIndex + 1) == -1;
    }
}
