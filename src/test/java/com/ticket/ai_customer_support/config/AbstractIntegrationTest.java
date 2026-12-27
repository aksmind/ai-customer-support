package com.ticket.ai_customer_support.config;

import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.PostgreSQLContainer;

public abstract class AbstractIntegrationTest {

    private static final PostgreSQLContainer<?> POSTGRES_CONTAINER =
            new PostgreSQLContainer<>("postgres:17-alpine")
                    .withDatabaseName("support_test_db")
                    .withUsername("support_test_user")
                    .withPassword("support_test_password");

    static {
        POSTGRES_CONTAINER.start();
    }

    @DynamicPropertySource
    static void configureProperties(DynamicPropertyRegistry registry) {

        registry.add("spring.datasource.url",
                POSTGRES_CONTAINER::getJdbcUrl);

        registry.add("spring.datasource.username",
                POSTGRES_CONTAINER::getUsername);

        registry.add("spring.datasource.password",
                POSTGRES_CONTAINER::getPassword);

        registry.add("spring.datasource.driver-class-name",
                POSTGRES_CONTAINER::getDriverClassName);
    }
}