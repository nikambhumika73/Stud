package com.studenthelp.backend.config;

import jakarta.annotation.PostConstruct;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.util.Arrays;

@Component
public class JwtStartupValidator {

    private static final String DEV_DEFAULT_SECRET = "dev-only-change-this-32-byte-minimum-secret-key-2026!";

    private final AppProperties properties;
    private final Environment environment;

    public JwtStartupValidator(AppProperties properties, Environment environment) {
        this.properties = properties;
        this.environment = environment;
    }

    @PostConstruct
    public void validate() {
        boolean isDevOrTest = Arrays.stream(environment.getActiveProfiles())
                .anyMatch(p -> p.equalsIgnoreCase("dev") || p.equalsIgnoreCase("test"));
        String secret = properties.getJwt().getSecret();
        if (secret == null || secret.getBytes(StandardCharsets.UTF_8).length < 32) {
            throw new IllegalStateException("JWT_SECRET must be at least 32 bytes.");
        }
        if (!isDevOrTest && DEV_DEFAULT_SECRET.equals(secret)) {
            throw new IllegalStateException("JWT_SECRET must be explicitly configured outside dev/test profiles.");
        }
    }
}
