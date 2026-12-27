
package com.ticket.ai_customer_support.ticket.application;

import com.ticket.ai_customer_support.exception.TicketNotFoundException;
import com.ticket.ai_customer_support.ticket.api.dto.request.CreateTicketRequest;
import com.ticket.ai_customer_support.ticket.api.dto.response.TicketResponse;
import com.ticket.ai_customer_support.ticket.api.mapper.TicketMapper;
import com.ticket.ai_customer_support.ticket.domain.Ticket;
import com.ticket.ai_customer_support.ticket.domain.TicketCategory;
import com.ticket.ai_customer_support.ticket.domain.TicketPriority;
import com.ticket.ai_customer_support.ticket.domain.TicketStatus;
import com.ticket.ai_customer_support.ticket.infrastructure.persistence.TicketRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.context.ApplicationEventPublisher;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class TicketServiceTest {

    private TicketRepository ticketRepository;
    private TicketMapper ticketMapper;
    private TicketService ticketService;
    private ApplicationEventPublisher publisher;

    @BeforeEach
    void setUp() {

        ticketRepository = mock(TicketRepository.class);
        ticketMapper = mock(TicketMapper.class);
        publisher = mock(ApplicationEventPublisher.class);


        ticketService = new TicketService(
                ticketRepository,
                ticketMapper,
                publisher
        );
    }

    @Test
    void createTicket_shouldSaveTicketWithInitialStatusAndPriority() {

        // Arrange
        UUID customerId = UUID.randomUUID();

        CreateTicketRequest request = new CreateTicketRequest(
                customerId,
                "Payment not received",
                "Amount deducted but merchant has not received it.",
                TicketCategory.PAYMENT
        );

        Instant now = Instant.parse("2026-12-26T10:00:00Z");

        TicketResponse expectedResponse = new TicketResponse(
                UUID.randomUUID(),
                customerId,
                request.subject(),
                request.description(),
                request.category(),
                TicketStatus.OPEN,
                TicketPriority.NORMAL,
                now,
                now
        );

        when(ticketRepository.save(any(Ticket.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        when(ticketMapper.toResponse(any(Ticket.class)))
                .thenReturn(expectedResponse);

        // Act
        TicketResponse actualResponse =
                ticketService.createTicket(request);

        // Assert
        ArgumentCaptor<Ticket> ticketCaptor =
                ArgumentCaptor.forClass(Ticket.class);

        verify(ticketRepository).save(ticketCaptor.capture());

        Ticket savedTicket = ticketCaptor.getValue();

        assertEquals(customerId, savedTicket.getCustomerId());
        assertEquals(request.subject(), savedTicket.getSubject());
        assertEquals(request.description(), savedTicket.getDescription());
        assertEquals(TicketCategory.PAYMENT, savedTicket.getCategory());

        assertEquals(TicketStatus.OPEN, savedTicket.getStatus());
        assertEquals(TicketPriority.NORMAL, savedTicket.getPriority());

        assertSame(expectedResponse, actualResponse);

        verify(ticketMapper).toResponse(savedTicket);
    }

    @Test
    void getTicketById_whenTicketExists_shouldReturnTicketResponse() {

        // Arrange
        UUID ticketId = UUID.randomUUID();
        UUID customerId = UUID.randomUUID();

        Ticket ticket = Ticket.create(
                customerId,
                "Payment issue",
                "Payment was deducted but not received.",
                TicketCategory.PAYMENT
        );

        Instant now = Instant.parse("2026-12-26T10:00:00Z");

        TicketResponse expectedResponse = new TicketResponse(
                ticketId,
                customerId,
                ticket.getSubject(),
                ticket.getDescription(),
                ticket.getCategory(),
                TicketStatus.OPEN,
                TicketPriority.NORMAL,
                now,
                now
        );

        when(ticketRepository.findById(ticketId))
                .thenReturn(Optional.of(ticket));

        when(ticketMapper.toResponse(ticket))
                .thenReturn(expectedResponse);

        // Act
        TicketResponse actualResponse =
                ticketService.getTicketById(ticketId);

        // Assert
        assertSame(expectedResponse, actualResponse);

        verify(ticketRepository).findById(ticketId);
        verify(ticketMapper).toResponse(ticket);
    }

    @Test
    void getTicketById_whenTicketDoesNotExist_shouldThrowException() {

        // Arrange
        UUID ticketId = UUID.randomUUID();

        when(ticketRepository.findById(ticketId))
                .thenReturn(Optional.empty());

        // Act and Assert
        TicketNotFoundException exception = assertThrows(
                TicketNotFoundException.class,
                () -> ticketService.getTicketById(ticketId)
        );

        assertTrue(exception.getMessage().contains(ticketId.toString()));

        verify(ticketRepository).findById(ticketId);

        verifyNoInteractions(ticketMapper);
    }
}
