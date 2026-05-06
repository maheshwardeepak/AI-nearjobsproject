package com.nearjobs.common.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.data.jpa.repository.config.EnableJpaAuditing;

/** Activates Spring Data JPA auditing so {@code @CreatedDate}/{@code @LastModifiedDate} fire. */
@Configuration
@EnableJpaAuditing
public class JpaAuditingConfig {
}
