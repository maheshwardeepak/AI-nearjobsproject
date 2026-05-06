package com.nearjobs.common.security;

import org.springframework.security.config.annotation.web.builders.HttpSecurity;

/**
 * Marker interface allowing later modules (e.g. {@code auth}) to register the
 * JWT authentication filter without amending {@link SecurityConfig}. Subsequent
 * implementation phases supply a Spring bean implementing this interface.
 */
@FunctionalInterface
public interface SecurityFilterChainCustomizer {

    /** Customise the filter chain — e.g. by inserting a JWT filter. */
    void customize(HttpSecurity http) throws Exception;
}
