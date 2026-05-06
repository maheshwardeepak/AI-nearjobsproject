package com.nearjobs;

import com.nearjobs.support.AbstractIntegrationTest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationContext;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Sanity check that the Spring application context boots successfully against
 * the Testcontainers PostGIS+Redis stack.
 */
class NearJobsApplicationTests extends AbstractIntegrationTest {

    @Autowired ApplicationContext context;

    @Test
    void contextLoads() {
        assertThat(context).isNotNull();
        assertThat(context.getBeanDefinitionCount()).isGreaterThan(50);
    }
}
