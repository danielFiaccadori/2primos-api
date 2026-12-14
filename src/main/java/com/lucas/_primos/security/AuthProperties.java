package com.lucas._primos.security;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

@ConfigurationProperties(prefix = "app.auth")
public record AuthProperties(
        String adminEmail,
        String adminPassword,
        String jwtSecret,
        @DefaultValue("86400000") long jwtExpirationMs
) {
}
