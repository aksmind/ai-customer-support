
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

}
