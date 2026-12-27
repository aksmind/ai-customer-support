
package com.ticket.ai_customer_support.ticket.api.dto.request;

import com.ticket.ai_customer_support.ticket.domain.TicketCategory;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.UUID;

public record CreateTicketRequest(

        @NotNull(message = "Customer ID is required")
        UUID customerId,

        @NotBlank(message = "Subject is required")
        @Size(min = 5, max = 150,
                message = "Subject must contain between 5 and 150 characters")
        String subject,

        @NotBlank(message = "Description is required")
        @Size(min = 10, max = 5000,
                message = "Description must contain between 10 and 5000 characters")
        String description,

        @NotNull(message = "Ticket category is required")
        TicketCategory category

) {
}
