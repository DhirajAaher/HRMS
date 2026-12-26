package com.blissapex.hrsp.config;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Component;

import java.util.Arrays;

/**
 * Logs non-blocking startup security warnings when production instances use
 * default fallback secrets or keep demo seeding enabled.
 */
@Slf4j
@Component
@Order(20)
public class SecurityStartupCheck implements CommandLineRunner {

    private static final String DEFAULT_DEV_JWT_SECRET =
            "Ymxpc3NhcGV4LWhyc3Atc3VwZXItc2VjcmV0LWtleS1mb3Itand0LWF1dGhlbnRpY2F0aW9uLTIwMjY=";

    private final Environment environment;
    private final String jwtSecret;
    private final String encryptionKey;
    private final boolean seedEnabled;

    public SecurityStartupCheck(
            Environment environment,
            @Value("${app.jwt.secret}") String jwtSecret,
            @Value("${app.security.encryption-key:}") String encryptionKey,
            @Value("${app.seed.enabled:true}") boolean seedEnabled
    ) {
        this.environment = environment;
        this.jwtSecret = jwtSecret;
        this.encryptionKey = encryptionKey;
        this.seedEnabled = seedEnabled;
    }

    @Override
    public void run(String... args) {
        boolean isProd = Arrays.stream(environment.getActiveProfiles())
                .anyMatch(p -> "prod".equalsIgnoreCase(p));
        if (!isProd) {
            return;
        }
        if (DEFAULT_DEV_JWT_SECRET.equals(jwtSecret)) {
            log.warn("SECURITY WARNING: Default JWT_SECRET fallback is active in production. "
                    + "Set a strong random JWT_SECRET environment variable in Railway.");
        }
        if (encryptionKey == null || encryptionKey.isBlank()) {
            log.warn("SECURITY WARNING: ENCRYPTION_KEY is not set; PII encryption key is derived from JWT_SECRET. "
                    + "Set a dedicated ENCRYPTION_KEY environment variable for stronger key separation.");
        }
        if (seedEnabled) {
            log.warn("SECURITY NOTICE: APP_SEED_ENABLED=true in production. "
                    + "Ensure all default seeded account passwords are changed and consider setting APP_SEED_ENABLED=false.");
        }
    }
}
