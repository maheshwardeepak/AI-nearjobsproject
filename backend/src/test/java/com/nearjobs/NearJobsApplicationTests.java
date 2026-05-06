package com.nearjobs;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.context.ApplicationContext;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Sanity test that the Spring application context boots successfully under
 * the {@code test} profile. Catches misconfigured beans, missing properties,
 * and broken imports as early as possible in CI.
 */
@SpringBootTest
@ActiveProfiles("test")
class NearJobsApplicationTests {

    @Autowired ApplicationContext context;

    @Test
    void contextLoads() {
        assertThat(context).isNotNull();
        assertThat(context.getBeanDefinitionCount()).isGreaterThan(50);
    }
}
