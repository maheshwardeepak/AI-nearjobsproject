package com.nearjobs.common.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.core.StringRedisTemplate;

/**
 * Provides a {@link StringRedisTemplate} for short string values (OTP hashes,
 * rate-limit counters, refresh-token blacklist). Object/JSON values use the
 * RTK-Query-style {@code Cache} abstraction in {@link CacheConfig}.
 */
@Configuration
public class RedisConfig {

    @Bean
    public StringRedisTemplate stringRedisTemplate(final RedisConnectionFactory factory) {
        return new StringRedisTemplate(factory);
    }
}
