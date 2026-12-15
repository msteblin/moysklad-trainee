package io.github.msteblin.Marketplace;

import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.containers.PostgreSQLContainer;

import java.security.SecureRandom;
import java.util.Base64;

public class AbstractIntegrationTest {
    public static final int REDIS_PORT = 6379;
    protected static final PostgreSQLContainer<?> MASTER_DB =
            new PostgreSQLContainer<>("postgres:18-alpine");
    protected static final PostgreSQLContainer<?> SHARD0_DB =
            new PostgreSQLContainer<>("postgres:18-alpine");
    protected static final PostgreSQLContainer<?> SHARD1_DB =
            new PostgreSQLContainer<>("postgres:18-alpine");
    protected static final GenericContainer<?> REDIS =
            new GenericContainer<>("redis:7-alpine").withExposedPorts(REDIS_PORT);

    protected static final String TEST_ENCRYPTION_KEY;

    static {
        MASTER_DB.start();
        SHARD0_DB.start();
        SHARD1_DB.start();
        REDIS.start();

        byte[] key = new byte[32];
        new SecureRandom().nextBytes(key);
        TEST_ENCRYPTION_KEY = Base64.getEncoder().encodeToString(key);
    }

    @DynamicPropertySource
    static void registerDataSources(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", MASTER_DB::getJdbcUrl);
        registry.add("spring.datasource.username", MASTER_DB::getUsername);
        registry.add("spring.datasource.password", MASTER_DB::getPassword);

        registry.add("spring.datasource.shard-0.url", SHARD0_DB::getJdbcUrl);
        registry.add("spring.datasource.shard-0.username", SHARD0_DB::getUsername);
        registry.add("spring.datasource.shard-0.password", SHARD0_DB::getPassword);

        registry.add("spring.datasource.shard-1.url", SHARD1_DB::getJdbcUrl);
        registry.add("spring.datasource.shard-1.username", SHARD1_DB::getUsername);
        registry.add("spring.datasource.shard-1.password", SHARD1_DB::getPassword);

        registry.add("spring.data.redis.host", REDIS::getHost);
        registry.add("spring.data.redis.port", () -> REDIS.getMappedPort(REDIS_PORT));
    }

    @DynamicPropertySource
    static void registerProperties(DynamicPropertyRegistry registry) {
        registry.add("app.crypto.ms-token-encryption-key", () -> TEST_ENCRYPTION_KEY);
    }
}
