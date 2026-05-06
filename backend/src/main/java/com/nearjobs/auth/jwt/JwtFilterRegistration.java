package com.nearjobs.auth.jwt;

import com.nearjobs.common.security.SecurityFilterChainCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

/**
 * Wires the {@link JwtAuthenticationFilter} into Spring Security's chain via
 * the {@link SecurityFilterChainCustomizer} extension hook declared by
 * {@link com.nearjobs.common.security.SecurityConfig}. Keeping this here
 * means the {@code common} module never needs to know about JWTs.
 */
@Configuration
public class JwtFilterRegistration {

    @Bean
    public SecurityFilterChainCustomizer jwtCustomizer(final JwtService jwt) {
        return http -> http.addFilterBefore(
                new JwtAuthenticationFilter(jwt),
                UsernamePasswordAuthenticationFilter.class);
    }
}
