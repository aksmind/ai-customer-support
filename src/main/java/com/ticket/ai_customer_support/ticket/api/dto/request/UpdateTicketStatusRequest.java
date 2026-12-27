
package com.ticket.ai_customer_support.ticket.api.dto.request;

import com.ticket.ai_customer_support.ticket.domain.TicketStatus;
import jakarta.validation.constraints.NotNull;

public record UpdateTicketStatusRequest(

        @NotNull(message = "Ticket status is required")
        TicketStatus status

) {
}
