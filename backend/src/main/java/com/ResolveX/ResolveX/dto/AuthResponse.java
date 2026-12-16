package com.ResolveX.ResolveX.dto;

public record AuthResponse(
        String token,
        Long id,
        String name,
        String email,
        String role
) {
}
