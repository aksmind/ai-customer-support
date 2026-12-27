package com.ticket.ai_customer_support.ticket.application;

import com.ticket.ai_customer_support.config.AbstractIntegrationTest;
import com.ticket.ai_customer_support.ticket.domain.TicketCategory;
import com.ticket.ai_customer_support.ticket.infrastructure.messaging.event.TicketCreatedEvent;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;

import java.time.Instant;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest(properties = "spring.kafka.listener.auto-startup=false")
class TicketEventProcessingServiceIntegrationTest
        extends AbstractIntegrationTest {

    @Autowired
    private TicketEventProcessingService processingService;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    void shouldProcessEventOnlyOnce() {

        TicketCreatedEvent event = createEvent("Payment issue");

        // First delivery should be processed.
        boolean firstResult = processingService.process(event);

        // Second delivery should be identified as a duplicate.
        boolean secondResult = processingService.process(event);

        assertThat(firstResult).isTrue();
        assertThat(secondResult).isFalse();

        Integer count = findEventCount(event.eventId());

        assertThat(count).isEqualTo(1);
    }

    @Test
    void shouldRollbackProcessedEventWhenProcessingFails() {

        TicketCreatedEvent event = createEvent("FAIL-Simulated failure");

        assertThatThrownBy(() -> processingService.process(event))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Simulated failure");

        // The failed transaction must not leave a processed-event record.
        Integer count = findEventCount(event.eventId());

        assertThat(count).isZero();
    }

    private TicketCreatedEvent createEvent(String subject) {

        return new TicketCreatedEvent(
                UUID.randomUUID(),
                UUID.randomUUID(),
                UUID.randomUUID(),
                subject,
                TicketCategory.PAYMENT,
                Instant.now()
        );
    }

    private Integer findEventCount(UUID eventId) {

        return jdbcTemplate.queryForObject(
                """
                SELECT COUNT(*)
                FROM processed_events
                WHERE event_id = ?
                """,
                Integer.class,
                eventId
        );
    }
}