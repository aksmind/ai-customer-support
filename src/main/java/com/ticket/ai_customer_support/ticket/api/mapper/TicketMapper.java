
package com.ticket.ai_customer_support.ticket.api.mapper;

import com.ticket.ai_customer_support.ticket.api.dto.response.TicketPageResponse;
import com.ticket.ai_customer_support.ticket.api.dto.response.TicketResponse;
import com.ticket.ai_customer_support.ticket.domain.Ticket;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Component;

@Component
public class TicketMapper {

    public TicketResponse toResponse(Ticket ticket) {

        return new TicketResponse(
                ticket.getTicketId(),
                ticket.getCustomerId(),
                ticket.getSubject(),
                ticket.getDescription(),
                ticket.getCategory(),
                ticket.getStatus(),
                ticket.getPriority(),
                ticket.getCreatedAt(),
                ticket.getUpdatedAt()
        );
    }

    public TicketPageResponse toPageResponse(Page<Ticket> ticketPage) {

        return new TicketPageResponse(
                ticketPage.getContent()
                        .stream()
                        .map(this::toResponse)
                        .toList(),

                ticketPage.getNumber(),
                ticketPage.getSize(),
                ticketPage.getTotalElements(),
                ticketPage.getTotalPages(),
                ticketPage.isFirst(),
                ticketPage.isLast()
        );
    }
}
