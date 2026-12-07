package com.lucas._primos.controller;

import com.lucas._primos.dto.AdminInfoResponse;
import com.lucas._primos.dto.LoginRequest;
import com.lucas._primos.dto.LoginResponse;
import com.lucas._primos.security.JwtService;
import com.lucas._primos.service.AuthService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;

    @PostMapping("/login")
    public ResponseEntity<LoginResponse> login(@Valid @RequestBody LoginRequest request) {
        return ResponseEntity.ok(authService.login(request));
    }

    @GetMapping("/me")
    public ResponseEntity<AdminInfoResponse> me(Authentication authentication) {
        return ResponseEntity.ok(new AdminInfoResponse(authentication.getName(), JwtService.ROLE_ADMIN));
    }
}
