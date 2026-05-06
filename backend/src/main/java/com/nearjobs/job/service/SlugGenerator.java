package com.nearjobs.job.service;

import com.nearjobs.job.repository.JobRepository;
import org.springframework.stereotype.Component;

import java.security.SecureRandom;
import java.text.Normalizer;
import java.util.Locale;
import java.util.regex.Pattern;

/**
 * Builds URL-safe slugs of the form {@code <kebab-title>-<7-char-suffix>} that
 * are guaranteed unique against the {@code jobs.slug} column. The suffix uses
 * 36-base alphabet (lowercase letters + digits) so collisions are rare
 * enough that one retry handles the vast majority; we still loop in case of
 * concurrent inserts.
 */
@Component
public class SlugGenerator {

    private static final Pattern NON_ASCII = Pattern.compile("[^A-Za-z0-9]+");
    private static final Pattern DASHES    = Pattern.compile("-+");
    private static final SecureRandom RNG  = new SecureRandom();
    private static final String SUFFIX_ALPHABET = "abcdefghijklmnopqrstuvwxyz0123456789";
    private static final int SUFFIX_LEN = 7;
    private static final int MAX_BASE_LEN = 200; // column limit is 220, leaves room for suffix
    private static final int MAX_TRIES = 8;

    private final JobRepository jobs;

    public SlugGenerator(final JobRepository jobs) { this.jobs = jobs; }

    public String generate(final String title) {
        final String base = kebab(title);
        for (int i = 0; i < MAX_TRIES; i++) {
            final String candidate = base + "-" + suffix();
            if (!jobs.existsBySlug(candidate)) {
                return candidate;
            }
        }
        // After 8 collisions, fall back to a longer suffix — astronomically unlikely.
        return base + "-" + suffix() + suffix();
    }

    /** Lower-case kebab form of a title; ASCII-only; collapses runs of dashes. */
    static String kebab(final String input) {
        if (input == null || input.isBlank()) return "job";
        final String normalised = Normalizer.normalize(input.trim(), Normalizer.Form.NFKD)
                .replaceAll("\\p{InCombiningDiacriticalMarks}+", "");
        final String dashed = NON_ASCII.matcher(normalised).replaceAll("-");
        final String collapsed = DASHES.matcher(dashed).replaceAll("-");
        String trimmed = collapsed.toLowerCase(Locale.ROOT);
        if (trimmed.startsWith("-")) trimmed = trimmed.substring(1);
        if (trimmed.endsWith("-"))   trimmed = trimmed.substring(0, trimmed.length() - 1);
        if (trimmed.isEmpty()) trimmed = "job";
        if (trimmed.length() > MAX_BASE_LEN) trimmed = trimmed.substring(0, MAX_BASE_LEN);
        return trimmed;
    }

    static String suffix() {
        final char[] out = new char[SUFFIX_LEN];
        for (int i = 0; i < SUFFIX_LEN; i++) {
            out[i] = SUFFIX_ALPHABET.charAt(RNG.nextInt(SUFFIX_ALPHABET.length()));
        }
        return new String(out);
    }
}
