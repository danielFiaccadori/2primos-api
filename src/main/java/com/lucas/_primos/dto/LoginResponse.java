package com.lucas._primos.dto;

public record LoginResponse(
        String token,
        String tokenType,
        long expiresIn
) {
}
