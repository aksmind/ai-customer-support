package com.ticket.ai_customer_support.ticket.application;

import com.ticket.ai_customer_support.ticket.infrastructure.messaging.event.TicketCreatedEvent;
import com.ticket.ai_customer_support.ticket.infrastructure.persistence.ProcessedEventRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Objects;

@Service
@Slf4j
@RequiredArgsConstructor
public class TicketEventProcessingService {

    private final ProcessedEventRepository processedEventRepository;

    @Transactional
    public boolean process(TicketCreatedEvent event) {

        Objects.requireNonNull(event, "Event cannot be null");
        Objects.requireNonNull(event.eventId(), "Event ID cannot be null");

        // Atomically claim this event ID.
        int inserted = processedEventRepository.claimEvent(
                event.eventId(),
                "TICKET_CREATED"
        );

        // Event was already processed.
        if (inserted == 0) {

            log.warn(
                    "Duplicate event detected. Skipping processing. Event ID: {}",
                    event.eventId()
            );

            return false;
        }

        // TEMPORARY: Retain our existing failure simulation.
        // This lets us verify that a failed transaction rolls back
        // the processed-event record before Kafka retries.
        if (event.subject().startsWith("FAIL-")) {

            log.error(
                    "Simulating processing failure for ticket: {}",
                    event.ticketId()
            );

            throw new IllegalStateException(
                    "Simulated failure for retry and DLT demonstration"
            );
        }

        // Actual business processing will be added here.
        log.info(
                "Processing ticket-created event. Event ID: {}, Ticket ID: {}",
                event.eventId(),
                event.ticketId()
        );

        return true;
    }
}