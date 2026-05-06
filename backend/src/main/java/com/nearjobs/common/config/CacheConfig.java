package com.nearjobs.common.config;

import com.github.benmanes.caffeine.cache.Caffeine;
import org.springframework.cache.CacheManager;
import org.springframework.cache.caffeine.CaffeineCacheManager;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Duration;

/**
 * Caffeine L1 cache. Each cache name lives in its own bucket with appropriate TTL.
 * Redis L2 (shared across instances) is configured separately for search-result caching.
 */
@Configuration
public class CacheConfig {

    public static final String CACHE_JOB_BY_ID         = "job-by-id";
    public static final String CACHE_EMPLOYER_PROFILE  = "employer-profile";
    public static final String CACHE_GEOCODE           = "geocode";

    @Bean
    public CacheManager cacheManager() {
        final CaffeineCacheManager mgr = new CaffeineCacheManager(
                CACHE_JOB_BY_ID, CACHE_EMPLOYER_PROFILE, CACHE_GEOCODE);
        mgr.setCaffeine(Caffeine.newBuilder()
                .expireAfterWrite(Duration.ofMinutes(5))
                .maximumSize(10_000));
        return mgr;
    }
}
