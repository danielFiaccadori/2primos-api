package com.lucas._primos.security;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "app.auth")
@Getter
@Setter
public class AuthProperties {

    private String adminEmail;
    private String adminPassword;
    private String jwtSecret;
    private long jwtExpirationMs = 86_400_000L;
}
