
package com.ticket.ai_customer_support.ticket.api;

import com.ticket.ai_customer_support.exception.TicketNotFoundException;
import com.ticket.ai_customer_support.ticket.api.dto.request.CreateTicketRequest;
import com.ticket.ai_customer_support.ticket.api.dto.response.TicketPageResponse;
import com.ticket.ai_customer_support.ticket.api.dto.response.TicketResponse;
import com.ticket.ai_customer_support.ticket.application.TicketService;
import com.ticket.ai_customer_support.ticket.domain.TicketCategory;
import com.ticket.ai_customer_support.ticket.domain.TicketPriority;
import com.ticket.ai_customer_support.ticket.domain.TicketStatus;
import com.ticket.ai_customer_support.ticket.domain.exception.InvalidTicketStatusTransitionException;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.mockito.ArgumentCaptor;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(TicketController.class)
class TicketControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private TicketService ticketService;

    // --------------------------------------------------
    // 1. Create Ticket - Successful Request
    // --------------------------------------------------

    @Test
    void createTicket_shouldReturn201_whenRequestIsValid()
            throws Exception {

        UUID ticketId = UUID.randomUUID();
        UUID customerId = UUID.randomUUID();

        TicketResponse response = new TicketResponse(
                ticketId,
                customerId,
                "Payment not received",
                "Amount deducted but merchant has not received it.",
                TicketCategory.PAYMENT,
                TicketStatus.OPEN,
                TicketPriority.NORMAL,
                Instant.parse("2026-12-26T10:00:00Z"),
                Instant.parse("2026-12-26T10:00:00Z")
        );

        given(ticketService.createTicket(any(CreateTicketRequest.class)))
                .willReturn(response);

        String requestBody = """
                {
                    "customerId": "%s",
                    "subject": "Payment not received",
                    "description": "Amount deducted but merchant has not received it.",
                    "category": "PAYMENT"
                }
                """.formatted(customerId);

        mockMvc.perform(post("/api/v1/tickets")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody))
                .andExpect(status().isCreated())
                .andExpect(header().exists("Location"))
                .andExpect(jsonPath("$.ticketId").value(ticketId.toString()))
                .andExpect(jsonPath("$.customerId").value(customerId.toString()))
                .andExpect(jsonPath("$.status").value("OPEN"))
                .andExpect(jsonPath("$.priority").value("NORMAL"));

        verify(ticketService).createTicket(any(CreateTicketRequest.class));
    }

    // --------------------------------------------------
    // 2. Create Ticket - Validation Failure
    // --------------------------------------------------

    @Test
    void createTicket_shouldReturn400_whenRequestIsInvalid()
            throws Exception {

        String requestBody = """
                {
                    "customerId": null,
                    "subject": "Hi",
                    "description": "",
                    "category": "PAYMENT"
                }
                """;

        mockMvc.perform(post("/api/v1/tickets")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.title").value("Validation Failed"))
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.errors").isArray());

        // Invalid request must not reach the service.
        verifyNoInteractions(ticketService);
    }

    // --------------------------------------------------
    // 3. Get Ticket - Ticket Not Found
    // --------------------------------------------------

    @Test
    void getTicketById_shouldReturn404_whenTicketDoesNotExist()
            throws Exception {

        UUID ticketId = UUID.randomUUID();

        given(ticketService.getTicketById(ticketId))
                .willThrow(new TicketNotFoundException(ticketId));

        mockMvc.perform(get("/api/v1/tickets/{ticketId}", ticketId))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.title").value("Ticket Not Found"))
                .andExpect(jsonPath("$.status").value(404));
    }

    // --------------------------------------------------
    // 4. Get Ticket - Invalid UUID
    // --------------------------------------------------

    @Test
    void getTicketById_shouldReturn400_whenTicketIdIsInvalid()
            throws Exception {

        mockMvc.perform(get("/api/v1/tickets/{ticketId}", "invalid-uuid"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.title").value("Invalid Parameter"))
                .andExpect(jsonPath("$.status").value(400));

        verifyNoInteractions(ticketService);
    }

    // --------------------------------------------------
    // 5. Search Tickets - Pagination and Sorting
    // --------------------------------------------------

    @Test
    void searchTickets_shouldApplyPaginationAndSorting()
            throws Exception {

        UUID customerId = UUID.randomUUID();

        TicketPageResponse response = new TicketPageResponse(
                List.of(),
                1,
                5,
                6,
                2,
                false,
                true
        );

        given(ticketService.searchTickets(
                eq(customerId),
                eq(TicketStatus.OPEN),
                eq(TicketCategory.PAYMENT),
                any(Pageable.class)
        )).willReturn(response);

        mockMvc.perform(get("/api/v1/tickets")
                        .param("customerId", customerId.toString())
                        .param("status", "OPEN")
                        .param("category", "PAYMENT")
                        .param("page", "1")
                        .param("size", "5")
                        .param("sort", "createdAt,desc"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.page").value(1))
                .andExpect(jsonPath("$.size").value(5))
                .andExpect(jsonPath("$.totalElements").value(6))
                .andExpect(jsonPath("$.totalPages").value(2))
                .andExpect(jsonPath("$.first").value(false))
                .andExpect(jsonPath("$.last").value(true));

        ArgumentCaptor<Pageable> pageableCaptor =
                ArgumentCaptor.forClass(Pageable.class);

        verify(ticketService).searchTickets(
                eq(customerId),
                eq(TicketStatus.OPEN),
                eq(TicketCategory.PAYMENT),
                pageableCaptor.capture()
        );

        Pageable actualPageable = pageableCaptor.getValue();

        assertEquals(1, actualPageable.getPageNumber());
        assertEquals(5, actualPageable.getPageSize());

        Sort.Order order = actualPageable.getSort().getOrderFor("createdAt");

        assertNotNull(order);
        assertEquals(Sort.Direction.DESC, order.getDirection());
    }

    // --------------------------------------------------
    // 6. Update Ticket Status - Invalid Transition
    // --------------------------------------------------

    @Test
    void updateTicketStatus_shouldReturn409_whenTransitionIsInvalid()
            throws Exception {

        UUID ticketId = UUID.randomUUID();

        given(ticketService.updateTicketStatus(
                eq(ticketId),
                eq(TicketStatus.RESOLVED)
        )).willThrow(
                new InvalidTicketStatusTransitionException(
                        TicketStatus.OPEN,
                        TicketStatus.RESOLVED
                )
        );

        String requestBody = """
                {
                    "status": "RESOLVED"
                }
                """;

        mockMvc.perform(patch("/api/v1/tickets/{ticketId}/status", ticketId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.title")
                        .value("Invalid Ticket Status Transition"))
                .andExpect(jsonPath("$.status").value(409));
    }
}
