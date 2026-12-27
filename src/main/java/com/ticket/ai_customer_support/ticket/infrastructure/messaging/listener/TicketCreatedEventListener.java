package com.ticket.ai_customer_support.ticket.infrastructure.messaging.listener;

import com.ticket.ai_customer_support.ticket.infrastructure.messaging.event.TicketCreatedEvent;
import com.ticket.ai_customer_support.ticket.infrastructure.messaging.producer.TicketEventPublisher;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Slf4j
@Component
@RequiredArgsConstructor
public class TicketCreatedEventListener {

    private final TicketEventPublisher ticketEventPublisher;

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void handle(TicketCreatedEvent event) {

        ticketEventPublisher.publish(event)
                .whenComplete((result, exception) -> {

                    if (exception != null) {
                        log.error(
                                "Failed to publish TicketCreatedEvent for ticketId: {}",
                                event.ticketId(),
                                exception
                        );
                        return;
                    }

                    log.info(
                            "TicketCreatedEvent published successfully. ticketId={}, topic={}, partition={}, offset={}",
                            event.ticketId(),
                            result.getRecordMetadata().topic(),
                            result.getRecordMetadata().partition(),
                            result.getRecordMetadata().offset()
                    );
                });
    }
}