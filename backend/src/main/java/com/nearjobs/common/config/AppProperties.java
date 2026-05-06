package com.nearjobs.common.config;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import java.util.List;

/**
 * Strongly-typed configuration bound to the {@code nearjobs.*} property tree.
 *
 * <p>Centralising config in a single record-of-records:
 * <ul>
 *     <li>gives Spring Boot's configuration metadata processor a target for IDE auto-complete,</li>
 *     <li>lets tests use {@code @TestConfiguration} to override sub-trees cleanly,</li>
 *     <li>makes it impossible to typo a property name without compile-time failure.</li>
 * </ul>
 */
@Validated
@ConfigurationProperties(prefix = "nearjobs")
public record AppProperties(
        Api api,
        Cors cors,
        Jwt jwt,
        Otp otp,
        RateLimit ratelimit,
        Twilio twilio,
        Mail mail,
        Storage storage,
        Search search,
        Job job,
        Frontend frontend
) {

    public record Api(@NotBlank String basePath) {}

    public record Cors(
            List<String> allowedOrigins,
            String allowedMethods,
            String allowedHeaders,
            boolean allowCredentials,
            @Min(0) long maxAgeSeconds
    ) {}

    public record Jwt(
            @NotBlank String secret,
            @Min(1) int accessTtlMinutes,
            @Min(1) int refreshTtlDays,
            @NotBlank String issuer
    ) {}

    public record Otp(
            @Min(4) int length,
            @Min(1) int ttlMinutes,
            @Min(1) int maxAttempts,
            @Min(1) int sendRatePerHour
    ) {}

    public record RateLimit(@Min(1) int globalPerMinute, @Min(1) int authPerMinute) {}

    public record Twilio(String accountSid, String authToken, String from, String provider) {}

    public record Mail(@NotBlank String from) {}

    public record Storage(S3 s3) {
        public record S3(
                String endpoint,
                String bucket,
                String accessKey,
                String secretKey,
                String region,
                boolean pathStyle,
                @Min(1) int presignedTtlMinutes
        ) {}
    }

    public record Search(
            @Min(1) int defaultRadiusKm,
            @Min(1) int maxRadiusKm,
            @Min(1) int cacheTtlSeconds
    ) {}

    public record Job(@Min(1) int defaultExpiryDays) {}

    public record Frontend(@NotBlank String baseUrl) {}
}
