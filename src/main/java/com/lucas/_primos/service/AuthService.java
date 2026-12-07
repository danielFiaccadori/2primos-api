package com.lucas._primos.service;

import com.lucas._primos.dto.LoginRequest;
import com.lucas._primos.dto.LoginResponse;
import com.lucas._primos.security.AuthProperties;
import com.lucas._primos.security.JwtService;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final AuthProperties authProperties;
    private final JwtService jwtService;
    private final PasswordEncoder passwordEncoder;

    @PostConstruct
    void validateCredentialsConfig() {
        if (authProperties.getAdminEmail() == null || authProperties.getAdminEmail().isBlank()) {
            throw new IllegalStateException("ADMIN_EMAIL deve ser configurado e não pode estar vazio");
        }
        if (authProperties.getAdminPassword() == null || authProperties.getAdminPassword().isBlank()) {
            throw new IllegalStateException("ADMIN_PASSWORD deve ser configurado e não pode estar vazio");
        }
    }

    public LoginResponse login(LoginRequest request) {
        String configuredEmail = authProperties.getAdminEmail().trim();
        String configuredPassword = authProperties.getAdminPassword();

        boolean emailMatches = configuredEmail.equalsIgnoreCase(request.email().trim());
        boolean passwordMatches = verifyPassword(request.password(), configuredPassword);

        if (!emailMatches || !passwordMatches) {
            throw new BadCredentialsException("E-mail ou senha inválidos");
        }

        String token = jwtService.generateToken(configuredEmail);
        return new LoginResponse(token, "Bearer", jwtService.getExpirationSeconds());
    }

    private boolean verifyPassword(String rawPassword, String configuredPassword) {
        if (configuredPassword.startsWith("$2a$")
                || configuredPassword.startsWith("$2b$")
                || configuredPassword.startsWith("$2y$")) {
            return passwordEncoder.matches(rawPassword, configuredPassword);
        }
        return MessageDigest.isEqual(
                rawPassword.getBytes(StandardCharsets.UTF_8),
                configuredPassword.getBytes(StandardCharsets.UTF_8)
        );
    }
}
