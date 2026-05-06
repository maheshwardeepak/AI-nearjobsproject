package com.nearjobs.common.config;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Confirms {@link AppProperties} binds correctly under the test profile, which
 * implicitly verifies all sub-records (Cors, Jwt, Otp, …) are wired up.
 */
@SpringBootTest
@ActiveProfiles("test")
class AppPropertiesBindingTest {

    @Autowired AppProperties props;

    @Test
    void bindsAllRequiredFields() {
        assertThat(props).isNotNull();
        assertThat(props.api().basePath()).isEqualTo("/api/v1");
        assertThat(props.jwt().accessTtlMinutes()).isEqualTo(15);
        assertThat(props.jwt().refreshTtlDays()).isEqualTo(30);
        assertThat(props.jwt().issuer()).isEqualTo("nearjobs");
        assertThat(props.otp().length()).isEqualTo(6);
        assertThat(props.otp().ttlMinutes()).isEqualTo(10);
        assertThat(props.otp().maxAttempts()).isEqualTo(5);
        assertThat(props.search().defaultRadiusKm()).isEqualTo(10);
        assertThat(props.search().maxRadiusKm()).isEqualTo(100);
        assertThat(props.job().defaultExpiryDays()).isEqualTo(30);
        assertThat(props.cors().allowedOrigins()).isNotEmpty();
    }
}
