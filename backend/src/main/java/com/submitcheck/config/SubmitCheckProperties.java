package com.submitcheck.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.List;

@ConfigurationProperties(prefix = "submitcheck")
public record SubmitCheckProperties(
        Security security,
        Storage storage,
        Uploads uploads,
        Ai ai
) {
    public record Security(
            String jwtSecret,
            long jwtExpirationSeconds,
            List<String> corsAllowedOrigins
    ) {}

    public record Storage(
            String mode,
            String localDir
    ) {}

    public record Uploads(
            long maxDocumentSizeBytes,
            long maxVideoSizeBytes
    ) {}

    public record Ai(
            boolean enabled,
            boolean detectionModelConfigured
    ) {}
}
