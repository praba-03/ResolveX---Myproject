package com.ResolveX.ResolveX.dto;

public record RegisterResponse(
        Long id,
        String name,
        String email,
        String role
) {
}
