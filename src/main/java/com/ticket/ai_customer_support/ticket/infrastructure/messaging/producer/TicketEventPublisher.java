package com.ticket.ai_customer_support.ticket.infrastructure.messaging.producer;

import com.ticket.ai_customer_support.ticket.infrastructure.messaging.config.KafkaTopicConfig;
import com.ticket.ai_customer_support.ticket.infrastructure.messaging.event.TicketCreatedEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.SendResult;
import org.springframework.stereotype.Component;

import java.util.concurrent.CompletableFuture;

@Slf4j
@Component
@RequiredArgsConstructor
public class TicketEventPublisher {

    private final KafkaTemplate<String, TicketCreatedEvent> kafkaTemplate;

    public CompletableFuture<SendResult<String, TicketCreatedEvent>> publish(
            TicketCreatedEvent event) {

        String key = event.ticketId().toString();

        return kafkaTemplate.send(
                KafkaTopicConfig.TICKET_EVENTS_TOPIC,
                key,
                event
        );
    }
}