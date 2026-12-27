
package com.ticket.ai_customer_support.ticket.api;

import com.ticket.ai_customer_support.config.AbstractIntegrationTest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.net.URI;
import java.util.UUID;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;

@SpringBootTest
@AutoConfigureMockMvc
class TicketApiIntegrationTest extends AbstractIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void createTicket_shouldPersistTicketAndAllowRetrieval() throws Exception {

        UUID customerId = UUID.randomUUID();

        String requestBody = """
                {
                    "customerId": "%s",
                    "subject": "Payment not received",
                    "description": "Amount deducted but merchant has not received it.",
                    "category": "PAYMENT"
                }
                """.formatted(customerId);

        // Create ticket.
        MvcResult createResult = mockMvc.perform(
                        post("/api/v1/tickets")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(requestBody)
                )
                .andExpect(status().isCreated())
                .andExpect(header().exists("Location"))
                .andExpect(jsonPath("$.customerId").value(customerId.toString()))
                .andExpect(jsonPath("$.subject").value("Payment not received"))
                .andExpect(jsonPath("$.category").value("PAYMENT"))
                .andExpect(jsonPath("$.status").value("OPEN"))
                .andExpect(jsonPath("$.priority").value("NORMAL"))
                .andReturn();

        // Extract ticket ID from the Location response header.
        String locationHeader = createResult.getResponse().getHeader("Location");

        URI location = URI.create(locationHeader);

        String ticketIdValue = location.getPath()
                .substring(location.getPath().lastIndexOf('/') + 1);

        UUID ticketId = UUID.fromString(ticketIdValue);

        // Retrieve the ticket using a separate HTTP request.
        mockMvc.perform(
                        get("/api/v1/tickets/{ticketId}", ticketId)
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.ticketId").value(ticketId.toString()))
                .andExpect(jsonPath("$.customerId").value(customerId.toString()))
                .andExpect(jsonPath("$.subject").value("Payment not received"))
                .andExpect(jsonPath("$.description")
                        .value("Amount deducted but merchant has not received it."))
                .andExpect(jsonPath("$.category").value("PAYMENT"))
                .andExpect(jsonPath("$.status").value("OPEN"))
                .andExpect(jsonPath("$.priority").value("NORMAL"));
    }


    @Test
    void updateTicketStatus_shouldPersistStatusChange() throws Exception {

        UUID customerId = UUID.randomUUID();

        String createRequest = """
            {
                "customerId": "%s",
                "subject": "Payment not received",
                "description": "Amount deducted but merchant has not received it.",
                "category": "PAYMENT"
            }
            """.formatted(customerId);

        // Create a ticket first.
        MvcResult createResult = mockMvc.perform(
                        post("/api/v1/tickets")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(createRequest)
                )
                .andExpect(status().isCreated())
                .andReturn();

        // Extract the generated ticket ID.
        String locationHeader =
                createResult.getResponse().getHeader("Location");

        URI location = URI.create(locationHeader);

        String ticketIdValue = location.getPath()
                .substring(location.getPath().lastIndexOf('/') + 1);

        UUID ticketId = UUID.fromString(ticketIdValue);

        // Update the ticket status from OPEN to IN_PROGRESS.
        String updateRequest = """
            {
                "status": "IN_PROGRESS"
            }
            """;

        mockMvc.perform(
                        patch("/api/v1/tickets/{ticketId}/status", ticketId)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(updateRequest)
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.ticketId").value(ticketId.toString()))
                .andExpect(jsonPath("$.status").value("IN_PROGRESS"));

        // Retrieve the ticket independently to verify persistence.
        mockMvc.perform(
                        get("/api/v1/tickets/{ticketId}", ticketId)
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.ticketId").value(ticketId.toString()))
                .andExpect(jsonPath("$.status").value("IN_PROGRESS"));
    }

    @Test
    void getTicketById_shouldReturn404WhenTicketDoesNotExist()
            throws Exception {

        UUID ticketId = UUID.randomUUID();

        mockMvc.perform(
                        get("/api/v1/tickets/{ticketId}", ticketId)
                )
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.title").value("Ticket Not Found"))
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.detail").exists());
    }


    @Test
    void createTicket_shouldReturn400WhenRequestIsInvalid()
            throws Exception {

        String invalidRequest = """
            {
                "customerId": null,
                "subject": "Hi",
                "description": "",
                "category": "PAYMENT"
            }
            """;

        mockMvc.perform(
                        post("/api/v1/tickets")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(invalidRequest)
                )
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.title").value("Validation Failed"))
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.errors").isArray());
    }


    @Test
    void updateTicketStatus_shouldReturn409WhenTransitionIsInvalid()
            throws Exception {

        UUID customerId = UUID.randomUUID();

        String createRequest = """
            {
                "customerId": "%s",
                "subject": "Payment not received",
                "description": "Amount deducted but merchant has not received it.",
                "category": "PAYMENT"
            }
            """.formatted(customerId);

        // Create a ticket. Its initial status is OPEN.
        MvcResult createResult = mockMvc.perform(
                        post("/api/v1/tickets")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(createRequest)
                )
                .andExpect(status().isCreated())
                .andReturn();

        UUID ticketId = extractTicketId(createResult);

        // OPEN -> RESOLVED is not an allowed transition.
        String updateRequest = """
            {
                "status": "RESOLVED"
            }
            """;

        mockMvc.perform(
                        patch("/api/v1/tickets/{ticketId}/status", ticketId)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(updateRequest)
                )
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.title")
                        .value("Invalid Ticket Status Transition"))
                .andExpect(jsonPath("$.status").value(409));

        // Verify that the failed transition did not modify the ticket.
        mockMvc.perform(
                        get("/api/v1/tickets/{ticketId}", ticketId)
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.ticketId").value(ticketId.toString()))
                .andExpect(jsonPath("$.status").value("OPEN"));
    }


    @Test
    void searchTickets_shouldReturnOnlyMatchingTickets()
            throws Exception {

        UUID customerId = UUID.randomUUID();
        UUID anotherCustomerId = UUID.randomUUID();

        // Ticket 1: matches all three search filters.
        createTicket(customerId, "PAYMENT");

        // Ticket 2: same customer, but different category.
        createTicket(customerId, "CARD");

        // Ticket 3: same category, but different customer.
        createTicket(anotherCustomerId, "PAYMENT");

        mockMvc.perform(
                        get("/api/v1/tickets")
                                .param("customerId", customerId.toString())
                                .param("status", "OPEN")
                                .param("category", "PAYMENT")
                                .param("page", "0")
                                .param("size", "10")
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.content[0].customerId")
                        .value(customerId.toString()))
                .andExpect(jsonPath("$.content[0].category").value("PAYMENT"))
                .andExpect(jsonPath("$.content[0].status").value("OPEN"));
    }


    // Helper method to create a ticket and return its generated ID.
    private UUID createTicket(UUID customerId, String category)
            throws Exception {

        String requestBody = """
            {
                "customerId": "%s",
                "subject": "Customer support request",
                "description": "Please investigate this customer support issue.",
                "category": "%s"
            }
            """.formatted(customerId, category);

        MvcResult result = mockMvc.perform(
                        post("/api/v1/tickets")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(requestBody)
                )
                .andExpect(status().isCreated())
                .andReturn();

        return extractTicketId(result);
    }


    // Extract the ticket ID from the Location response header.
    private UUID extractTicketId(MvcResult result) {

        String locationHeader = result.getResponse().getHeader("Location");

        URI location = URI.create(locationHeader);

        String ticketIdValue = location.getPath()
                .substring(location.getPath().lastIndexOf('/') + 1);

        return UUID.fromString(ticketIdValue);
    }

}
