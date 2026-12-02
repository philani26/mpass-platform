package com.seedinc.orbit.config;

import java.util.List;

import org.springframework.boot.context.properties.ConfigurationProperties;

/** The {@code orbit.*} settings from application.yml (each backed by an environment variable). */
@ConfigurationProperties(prefix = "orbit")
public record OrbitProperties(
    String jwtSecret,
    long jwtTtlMinutes,
    List<String> corsOrigins,
    String storageDir,
    String resetPasswordUrl,
    long resetOtpTtlMinutes,
    String adminEmail,
    String adminPassword) {
}
