package com.nearjobs.user.service;

import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Pure-Java tests for {@link JobseekerProfileService#normaliseTokens(List, int)}.
 * Demonstrates the trim/lowercase/dedupe/cap pipeline without spinning Spring.
 */
class TokenNormalisationTest {

    @Test
    void trimsLowercasesAndDedupesPreservingOrder() {
        final List<String> out = JobseekerProfileService.normaliseTokens(
                Arrays.asList("  Java ", "spring", "JAVA", "Spring", "react"), 30);
        assertThat(out).containsExactly("java", "spring", "react");
    }

    @Test
    void dropsBlanksAndNulls() {
        final List<String> out = JobseekerProfileService.normaliseTokens(
                Arrays.asList(null, "", "  ", "go"), 30);
        assertThat(out).containsExactly("go");
    }

    @Test
    void capsAtMax() {
        final List<String> in = java.util.stream.IntStream.range(0, 50)
                .mapToObj(i -> "skill-" + i)
                .toList();
        final List<String> out = JobseekerProfileService.normaliseTokens(in, 5);
        assertThat(out).hasSize(5);
        assertThat(out.get(0)).isEqualTo("skill-0");
    }

    @Test
    void nullInputReturnsEmptyMutableList() {
        final List<String> out = JobseekerProfileService.normaliseTokens(null, 5);
        assertThat(out).isEmpty();
        // Mutability check: must not throw on .add.
        out.add("ok");
        assertThat(out).containsExactly("ok");
    }
}
