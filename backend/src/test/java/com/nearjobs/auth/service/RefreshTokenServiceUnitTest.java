package com.nearjobs.auth.service;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class RefreshTokenServiceUnitTest {

    @Test
    void sha256IsDeterministic() {
        final String a = RefreshTokenService.sha256("hello");
        final String b = RefreshTokenService.sha256("hello");
        assertThat(a).isEqualTo(b);
    }

    @Test
    void sha256DiffersForDifferentInput() {
        assertThat(RefreshTokenService.sha256("a")).isNotEqualTo(RefreshTokenService.sha256("b"));
    }

    @Test
    void sha256ProducesFixedLengthBase64() {
        // SHA-256 -> 32 bytes -> 44 chars base64 (with padding).
        assertThat(RefreshTokenService.sha256("anything").length()).isEqualTo(44);
    }
}
