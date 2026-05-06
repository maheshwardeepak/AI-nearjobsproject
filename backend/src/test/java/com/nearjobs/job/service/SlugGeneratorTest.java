package com.nearjobs.job.service;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Unit tests for the pure {@link SlugGenerator#kebab} helper. The full
 * generator (which depends on JobRepository) is exercised in
 * JobLifecycleApiTest via the create endpoint.
 */
class SlugGeneratorTest {

    @Test
    void kebabsAsciiSimple() {
        assertThat(SlugGenerator.kebab("Senior React Engineer"))
                .isEqualTo("senior-react-engineer");
    }

    @Test
    void stripsAccentsAndDiacritics() {
        assertThat(SlugGenerator.kebab("Café Manager — Mumbai"))
                .isEqualTo("cafe-manager-mumbai");
    }

    @Test
    void collapsesMultipleSeparators() {
        assertThat(SlugGenerator.kebab("Java   //   Spring   ::   Senior"))
                .isEqualTo("java-spring-senior");
    }

    @Test
    void handlesNonLatinScripts() {
        // Devanagari "नौकरी" → no ASCII mapping → pure non-letters → fallback "job"
        assertThat(SlugGenerator.kebab("नौकरी")).isEqualTo("job");
    }

    @Test
    void emptyAndNullInputsFallBackToJob() {
        assertThat(SlugGenerator.kebab(null)).isEqualTo("job");
        assertThat(SlugGenerator.kebab("")).isEqualTo("job");
        assertThat(SlugGenerator.kebab("   ")).isEqualTo("job");
    }

    @Test
    void suffixIsAlphanumericLowercaseAndCorrectLength() {
        for (int i = 0; i < 50; i++) {
            final String s = SlugGenerator.suffix();
            assertThat(s).hasSize(7);
            assertThat(s).matches("[a-z0-9]{7}");
        }
    }
}
