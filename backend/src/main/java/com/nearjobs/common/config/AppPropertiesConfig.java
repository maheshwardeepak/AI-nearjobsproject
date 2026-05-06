package com.nearjobs.common.config;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Configuration;

/** Activates {@link AppProperties} binding for the entire application. */
@Configuration
@EnableConfigurationProperties(AppProperties.class)
public class AppPropertiesConfig {
}
