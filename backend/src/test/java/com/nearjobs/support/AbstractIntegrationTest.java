package com.nearjobs.support;

import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.utility.DockerImageName;

/**
 * Base class for integration tests that need a real PostgreSQL+PostGIS DB and
 * a real Redis instance. Containers are started once per JVM and reused across
 * test classes via the static initialiser block.
 *
 * <p>The Postgres image used is {@code postgis/postgis:16-3.4} which ships
 * the PostGIS extension already loaded; this matches the production image.
 */
@SpringBootTest
@ActiveProfiles("test")
@Testcontainers
public abstract class AbstractIntegrationTest {

    @SuppressWarnings("resource")
    static final PostgreSQLContainer<?> POSTGRES =
            new PostgreSQLContainer<>(DockerImageName.parse("postgis/postgis:16-3.4")
                    .asCompatibleSubstituteFor("postgres"))
                    .withDatabaseName("nearjobs_test")
                    .withUsername("nearjobs")
                    .withPassword("nearjobs")
                    .withReuse(true);

    @SuppressWarnings({"resource", "rawtypes"})
    static final GenericContainer REDIS =
            new GenericContainer<>(DockerImageName.parse("redis:7-alpine"))
                    .withExposedPorts(6379)
                    .withReuse(true);

    static {
        POSTGRES.start();
        REDIS.start();
    }

    @DynamicPropertySource
    static void registerDynamicProperties(final DynamicPropertyRegistry r) {
        r.add("spring.datasource.url",      POSTGRES::getJdbcUrl);
        r.add("spring.datasource.username", POSTGRES::getUsername);
        r.add("spring.datasource.password", POSTGRES::getPassword);
        r.add("spring.data.redis.host",     REDIS::getHost);
        r.add("spring.data.redis.port",     () -> REDIS.getMappedPort(6379));
    }
}
