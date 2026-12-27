
package com.ticket.ai_customer_support.ticket.infrastructure.messaging.event;

import com.ticket.ai_customer_support.ticket.domain.TicketCategory;

import java.time.Instant;
import java.util.UUID;

public record TicketCreatedEvent(

        UUID eventId,

        UUID ticketId,

        UUID customerId,

        String subject,

        TicketCategory category,

        Instant createdAt

) {
}
