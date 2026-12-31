package com.schoolvan.tracking.config;

import java.util.List;
import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "app")
public record AppProperties(
        String phase,
        Cors cors,
        Jwt jwt,
        BootstrapAdmin bootstrapAdmin,
        StudentCode studentCode,
        Otp otp,
        GoogleMaps googleMaps,
        Firebase firebase,
        RateLimit rateLimit
) {
    public record Cors(List<String> allowedOrigins) {
        public Cors {
            allowedOrigins = allowedOrigins == null ? List.of() : List.copyOf(allowedOrigins);
        }
    }

    public record Jwt(String secret, long accessExpirationMs, long refreshExpirationMs) {}

    public record BootstrapAdmin(String email, String mobile, String password, String fullName) {}

    public record StudentCode(String prefix, int academicYear) {}

    public record Otp(int expiryMinutes, int maxAttempts, String deliveryMode, String fromEmail) {}

    public record GoogleMaps(String serverApiKey, int etaThrottleSeconds) {
        public boolean isConfigured() {
            return serverApiKey != null && !serverApiKey.isBlank() && !serverApiKey.startsWith("your_");
        }
    }

    public record Firebase(boolean enabled, String serviceAccountPath) {}

    public record RateLimit(int authMaxPerMinute, int otpMaxPerMinute) {}
}
