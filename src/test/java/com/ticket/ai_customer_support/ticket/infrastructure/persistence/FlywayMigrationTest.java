
package com.ticket.ai_customer_support.ticket.infrastructure.persistence;

import com.ticket.ai_customer_support.config.AbstractIntegrationTest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.boot.test.context.SpringBootTest;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
class FlywayMigrationTest extends AbstractIntegrationTest {

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    void migration_shouldCreateTicketsTable() {

        Integer tableCount = jdbcTemplate.queryForObject(
                """
                SELECT COUNT(*)
                FROM information_schema.tables
                WHERE table_schema = 'public'
                  AND table_name = 'tickets'
                """,
                Integer.class
        );

        assertThat(tableCount).isEqualTo(1);
    }

    @Test
    void migration_shouldCreateExpectedIndexes() {

        Integer indexCount = jdbcTemplate.queryForObject(
                """
                SELECT COUNT(*)
                FROM pg_indexes
                WHERE schemaname = 'public'
                  AND tablename = 'tickets'
                  AND indexname IN (
                      'idx_tickets_customer_created_at',
                      'idx_tickets_status_created_at'
                  )
                """,
                Integer.class
        );

        assertThat(indexCount).isEqualTo(2);
    }

    @Test
    void migration_shouldRecordVersionOne() {

        String migrationVersion = jdbcTemplate.queryForObject(
                """
                SELECT version
                FROM flyway_schema_history
                WHERE version = '1'
                  AND success = TRUE
                """,
                String.class
        );

        assertThat(migrationVersion).isEqualTo("1");
    }
}
