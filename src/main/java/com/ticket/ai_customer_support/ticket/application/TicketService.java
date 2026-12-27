
package com.ticket.ai_customer_support.ticket.application;

import com.ticket.ai_customer_support.exception.TicketNotFoundException;
import com.ticket.ai_customer_support.ticket.api.dto.request.CreateTicketRequest;
import com.ticket.ai_customer_support.ticket.api.dto.response.TicketPageResponse;
import com.ticket.ai_customer_support.ticket.api.dto.response.TicketResponse;
import com.ticket.ai_customer_support.ticket.api.mapper.TicketMapper;
import com.ticket.ai_customer_support.ticket.domain.Ticket;
import com.ticket.ai_customer_support.ticket.domain.TicketCategory;
import com.ticket.ai_customer_support.ticket.domain.TicketStatus;
import com.ticket.ai_customer_support.ticket.infrastructure.messaging.event.TicketCreatedEvent;
import com.ticket.ai_customer_support.ticket.infrastructure.persistence.TicketRepository;
import com.ticket.ai_customer_support.ticket.infrastructure.persistence.specification.TicketSpecifications;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
@RequiredArgsConstructor
public class TicketService {

    private final TicketRepository ticketRepository;
    private final TicketMapper ticketMapper;
    private final ApplicationEventPublisher applicationEventPublisher;

    @Transactional
    public TicketResponse createTicket(CreateTicketRequest request) {

        // Create the domain entity
        Ticket ticket = Ticket.create(
                request.customerId(),
                request.subject(),
                request.description(),
                request.category()
        );

        // Persist the ticket
        Ticket savedTicket = ticketRepository.save(ticket);

        // Create an immutable integration event
        TicketCreatedEvent event = new TicketCreatedEvent(
                UUID.randomUUID(),
                savedTicket.getTicketId(),
                savedTicket.getCustomerId(),
                savedTicket.getSubject(),
                savedTicket.getCategory(),
                savedTicket.getCreatedAt()
        );

        // Publish a Spring application event.
        // Kafka publishing happens after the DB transaction commits.
        applicationEventPublisher.publishEvent(event);

        // Convert entity into API response
        return ticketMapper.toResponse(savedTicket);
    }


    @Transactional(readOnly = true)
    public TicketResponse getTicketById(UUID ticketId) {

        Ticket ticket = ticketRepository.findById(ticketId)
                .orElseThrow(() -> new TicketNotFoundException(ticketId));

        return ticketMapper.toResponse(ticket);
    }


    @Transactional(readOnly = true)
    public TicketPageResponse searchTickets(
            UUID customerId,
            TicketStatus status,
            TicketCategory category,
            Pageable pageable
    ) {

        Specification<Ticket> specification =
                TicketSpecifications.withFilters(
                        customerId,
                        status,
                        category
                );

        Page<Ticket> ticketPage =
                ticketRepository.findAll(specification, pageable);

        return ticketMapper.toPageResponse(ticketPage);
    }

    @Transactional
    public TicketResponse updateTicketStatus(
            UUID ticketId,
            TicketStatus newStatus) {

        Ticket ticket = ticketRepository.findById(ticketId)
                .orElseThrow(() ->
                        new TicketNotFoundException(ticketId)
                );

        ticket.changeStatus(newStatus);

        // Flush so that optimistic locking and @PreUpdate
        // execute before we construct the response.
        ticketRepository.flush();

        return ticketMapper.toResponse(ticket);
    }


}
