package com.nearjobs;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * NearJobs - production-ready location-aware job marketplace.
 *
 * <p>This is the single Spring Boot entry point for the modular monolith.
 * Domain modules live under {@code com.nearjobs.<module>} and are wired together by
 * Spring's component scanning. The application enables:
 * <ul>
 *     <li>{@link EnableCaching} - Caffeine L1 + Redis L2 caching for hot read paths.</li>
 *     <li>{@link EnableAsync}    - asynchronous notification dispatch &amp; non-blocking workflows.</li>
 *     <li>{@link EnableScheduling} - daily recommendations, hourly job-expiry sweep, etc.</li>
 * </ul>
 */
@SpringBootApplication
@EnableCaching
@EnableAsync
@EnableScheduling
public class NearJobsApplication {

    public static void main(final String[] args) {
        SpringApplication.run(NearJobsApplication.class, args);
    }
}
