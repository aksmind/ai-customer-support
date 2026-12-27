package com.ticket.ai_customer_support.ticket.infrastructure.messaging.consumer;

import com.ticket.ai_customer_support.ticket.application.TicketEventProcessingService;
import com.ticket.ai_customer_support.ticket.infrastructure.messaging.config.KafkaTopicConfig;
import com.ticket.ai_customer_support.ticket.infrastructure.messaging.event.TicketCreatedEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
@Slf4j
@RequiredArgsConstructor
public class TicketCreatedEventConsumer {

    private final TicketEventProcessingService processingService;

    @KafkaListener(
            topics = KafkaTopicConfig.TICKET_EVENTS_TOPIC,
            concurrency = "3"
    )
    public void consume(ConsumerRecord<String, TicketCreatedEvent> record) {

        TicketCreatedEvent event = record.value();

        log.info("========== KAFKA EVENT RECEIVED ==========");
        log.info("Consumer Thread: {}", Thread.currentThread().getName());
        log.info("Kafka Key      : {}", record.key());
        log.info("Partition      : {}", record.partition());
        log.info("Offset         : {}", record.offset());
        log.info("Event ID       : {}", event.eventId());
        log.info("Ticket ID      : {}", event.ticketId());

        boolean processed = processingService.process(event);

        if (!processed) {
            log.warn(
                    "Duplicate event skipped. Event ID: {}",
                    event.eventId()
            );
            return;
        }

        log.info("Ticket event processed successfully.");
        log.info("==========================================");
    }
}