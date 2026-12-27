
package com.ticket.ai_customer_support.ticket.api.dto.response;

import com.ticket.ai_customer_support.ticket.domain.TicketCategory;
import com.ticket.ai_customer_support.ticket.domain.TicketPriority;
import com.ticket.ai_customer_support.ticket.domain.TicketStatus;

import java.time.Instant;
import java.util.UUID;

public record TicketResponse(

        UUID ticketId,

        UUID customerId,

        String subject,

        String description,

        TicketCategory category,

        TicketStatus status,

        TicketPriority priority,

        Instant createdAt,

        Instant updatedAt

) {
}
