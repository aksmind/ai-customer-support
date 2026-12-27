
package com.ticket.ai_customer_support.ticket.infrastructure.messaging.consumer;

import com.ticket.ai_customer_support.ticket.infrastructure.messaging.config.KafkaTopicConfig;
import com.ticket.ai_customer_support.ticket.infrastructure.messaging.event.TicketCreatedEvent;
import lombok.extern.slf4j.Slf4j;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
@Slf4j
public class TicketCreatedEventConsumer {

    @KafkaListener(
            topics = KafkaTopicConfig.TICKET_EVENTS_TOPIC,
            concurrency = "3"
    )
    public void consume(ConsumerRecord<String, TicketCreatedEvent> record) {

        TicketCreatedEvent event = record.value();

        if (event.subject().startsWith("FAIL-")) {
            log.error("Simulating processing failure for ticket: {}",
                    event.ticketId());

            throw new IllegalStateException(
                    "Simulated failure for retry and DLT demonstration"
            );
        }

        log.info("========== KAFKA EVENT RECEIVED ==========");

        log.info("Kafka Key      : {}", record.key());
        log.info("Topic          : {}", record.topic());
        log.info("Partition      : {}", record.partition());
        log.info("Offset         : {}", record.offset());

        log.info("Event ID       : {}", event.eventId());
        log.info("Ticket ID      : {}", event.ticketId());
        log.info("Customer ID    : {}", event.customerId());
        log.info("Subject        : {}", event.subject());
        log.info("Category       : {}", event.category());
        log.info("Created At     : {}", event.createdAt());

        log.info("Consumer Thread : {}", Thread.currentThread().getName());

        log.info("==========================================");
    }
}
