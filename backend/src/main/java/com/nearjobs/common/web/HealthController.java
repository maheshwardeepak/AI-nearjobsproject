package com.nearjobs.common.web;

import com.nearjobs.common.config.AppProperties;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.info.BuildProperties;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.lang.management.ManagementFactory;
import java.time.Duration;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

/**
 * Lightweight, public health/info endpoint that complements Spring Actuator.
 * Returns version, environment, uptime, and feature-flag-style booleans the
 * frontend can read at boot to render conditional UI.
 *
 * <p>Mounted under {@code /api/v1/health} to be reachable through the same
 * routing as the rest of the API; Actuator probes remain at {@code /actuator/*}.
 */
@RestController
@RequestMapping("${nearjobs.api.base-path}/health")
@Tag(name = "Health", description = "Service version, uptime and capability advertisement.")
public class HealthController {

    private final AppProperties props;
    private final Optional<BuildProperties> buildProps;
    private final String activeProfile;

    public HealthController(final AppProperties props,
                            final Optional<BuildProperties> buildProps,
                            @Value("${spring.profiles.active:default}") final String activeProfile) {
        this.props = props;
        this.buildProps = buildProps;
        this.activeProfile = activeProfile;
    }

    @GetMapping
    @Operation(summary = "Service liveness, version and capabilities.")
    public Map<String, Object> health() {
        final long uptimeMs = ManagementFactory.getRuntimeMXBean().getUptime();
        final Map<String, Object> response = new LinkedHashMap<>();
        response.put("status",       "UP");
        response.put("name",         "nearjobs-backend");
        response.put("version",      buildProps.map(BuildProperties::getVersion).orElse("dev"));
        response.put("buildTime",    buildProps.map(BuildProperties::getTime).orElse(null));
        response.put("environment",  activeProfile);
        response.put("apiBasePath",  props.api().basePath());
        response.put("uptime",       Duration.ofMillis(uptimeMs).toString());
        response.put("startedAt",    Instant.now().minusMillis(uptimeMs).toString());
        response.put("capabilities", Map.of(
                "otp",          true,
                "geosearch",    true,
                "websocket",    true,
                "presignedS3",  true,
                "smsProvider",  props.twilio().provider()));
        return response;
    }
}
