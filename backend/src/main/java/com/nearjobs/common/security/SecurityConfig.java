package com.nearjobs.common.security;

import com.nearjobs.common.config.AppProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.security.web.header.writers.ReferrerPolicyHeaderWriter;
import org.springframework.web.cors.CorsConfigurationSource;

import java.io.IOException;
import java.net.URI;
import java.time.OffsetDateTime;
import java.util.List;

/**
 * Foundational security wiring for NearJobs.
 *
 * <p>Stateless JWT-based API. CSRF is disabled because the API is consumed via
 * {@code Authorization: Bearer <jwt>} headers and never via session cookies.
 * The actual JWT authentication filter is contributed by the {@code auth}
 * module via a {@link SecurityFilterChainCustomizer} bean; this class only
 * owns transport-level concerns (CORS, headers, public endpoints, error
 * rendering).
 */
@Configuration
@EnableMethodSecurity(prePostEnabled = true)
public class SecurityConfig {

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder(12);
    }

    @Bean
    public AuthenticationManager authenticationManager(final AuthenticationConfiguration cfg) throws Exception {
        return cfg.getAuthenticationManager();
    }

    @Bean
    public AuthenticationEntryPoint authenticationEntryPoint() {
        return (request, response, authException) -> writeProblem(
                response, 401, "unauthorized", "Authentication required.", request.getRequestURI());
    }

    @Bean
    public AccessDeniedHandler accessDeniedHandler() {
        return (request, response, accessDeniedException) -> writeProblem(
                response, 403, "forbidden", "Access is denied.", request.getRequestURI());
    }

    @Bean
    public SecurityFilterChain securityFilterChain(
            final HttpSecurity http,
            @Qualifier("corsConfigurationSource") final CorsConfigurationSource corsSource,
            final AppProperties props,
            final AuthenticationEntryPoint entryPoint,
            final AccessDeniedHandler accessDeniedHandler,
            final List<SecurityFilterChainCustomizer> customizers) throws Exception {

        http
            .cors(c -> c.configurationSource(corsSource))
            .csrf(csrf -> csrf.disable())
            .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .exceptionHandling(eh -> eh
                    .authenticationEntryPoint(entryPoint)
                    .accessDeniedHandler(accessDeniedHandler))
            .headers(h -> h
                .frameOptions(f -> f.deny())
                .contentTypeOptions(c -> {})
                .referrerPolicy(r -> r.policy(ReferrerPolicyHeaderWriter.ReferrerPolicy.STRICT_ORIGIN_WHEN_CROSS_ORIGIN))
                .httpStrictTransportSecurity(hsts -> hsts
                        .includeSubDomains(true)
                        .maxAgeInSeconds(31536000)))
            .authorizeHttpRequests(auth -> auth
                .requestMatchers(HttpMethod.OPTIONS, "/**").permitAll()
                // Defence-in-depth: every /admin/** route requires the ADMIN role at the
                // URL layer in addition to the @PreAuthorize on the controller. If a future
                // refactor accidentally drops the @PreAuthorize, this gate still holds.
                .requestMatchers(props.api().basePath() + "/admin/**").hasRole("ADMIN")
                .requestMatchers(
                        "/actuator/health/**",
                        "/actuator/info",
                        "/actuator/prometheus",
                        "/v3/api-docs/**",
                        "/swagger-ui/**",
                        "/swagger-ui.html",
                        props.api().basePath() + "/auth/**",
                        props.api().basePath() + "/jobs/search",
                        props.api().basePath() + "/jobs/featured",
                        props.api().basePath() + "/jobs/nearby",
                        props.api().basePath() + "/jobs/*/by-slug",
                        props.api().basePath() + "/health",
                        "/error"
                ).permitAll()
                .anyRequest().authenticated());

        // Allow other modules (e.g. JWT auth filter) to extend the chain.
        for (final SecurityFilterChainCustomizer c : customizers) {
            c.customize(http);
        }
        return http.build();
    }

    private static void writeProblem(final jakarta.servlet.http.HttpServletResponse response,
                                     final int status,
                                     final String code,
                                     final String detail,
                                     final String path) throws IOException {
        response.setStatus(status);
        response.setContentType(MediaType.APPLICATION_PROBLEM_JSON_VALUE);
        final String body = """
                {
                  "type": "%s",
                  "title": "%s",
                  "status": %d,
                  "detail": "%s",
                  "instance": "%s",
                  "code": "%s",
                  "timestamp": "%s"
                }
                """.formatted(
                        URI.create("https://nearjobs.local/errors/" + code),
                        statusReason(status),
                        status,
                        detail,
                        path,
                        code,
                        OffsetDateTime.now());
        response.getWriter().write(body);
    }

    private static String statusReason(final int status) {
        return switch (status) {
            case 401 -> "Unauthorized";
            case 403 -> "Forbidden";
            default  -> "Error";
        };
    }
}
