package com.ResolveX.ResolveX.dto;

public record RegisterRequest(
        String name,
        String email,
        String password
) {
}
