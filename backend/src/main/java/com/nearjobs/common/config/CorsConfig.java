package com.nearjobs.common.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.util.Arrays;
import java.util.List;

/** Allowlisted CORS configuration driven by {@link AppProperties.Cors}. */
@Configuration
public class CorsConfig {

    @Bean
    public UrlBasedCorsConfigurationSource corsConfigurationSource(final AppProperties props) {
        final AppProperties.Cors cors = props.cors();
        final CorsConfiguration cfg = new CorsConfiguration();

        cfg.setAllowedOrigins(cors.allowedOrigins() == null ? List.of() : cors.allowedOrigins());
        cfg.setAllowedMethods(Arrays.asList(cors.allowedMethods().split(",")));
        cfg.setAllowedHeaders(List.of(cors.allowedHeaders()));
        cfg.setAllowCredentials(cors.allowCredentials());
        cfg.setMaxAge(cors.maxAgeSeconds());
        cfg.addExposedHeader("X-Request-Id");
        cfg.addExposedHeader("X-Total-Count");

        final UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", cfg);
        return source;
    }
}
