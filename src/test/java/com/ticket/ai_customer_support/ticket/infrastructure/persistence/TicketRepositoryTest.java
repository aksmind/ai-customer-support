
package com.ticket.ai_customer_support.ticket.infrastructure.persistence;

import com.ticket.ai_customer_support.config.AbstractIntegrationTest;
import com.ticket.ai_customer_support.ticket.domain.Ticket;
import com.ticket.ai_customer_support.ticket.domain.TicketCategory;
import com.ticket.ai_customer_support.ticket.domain.TicketStatus;
import com.ticket.ai_customer_support.ticket.infrastructure.persistence.specification.TicketSpecifications;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.jdbc.core.JdbcTemplate;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
@AutoConfigureTestDatabase(
        replace = AutoConfigureTestDatabase.Replace.NONE
)
class TicketRepositoryTest extends AbstractIntegrationTest {

    @Autowired
    private TicketRepository ticketRepository;

    @Autowired
    private TestEntityManager entityManager;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    // --------------------------------------------------
    // 1. Save and retrieve ticket
    // --------------------------------------------------

    @Test
    void saveTicket_shouldPersistAndRetrieveSuccessfully() {

        // Arrange
        UUID customerId = UUID.randomUUID();

        Ticket ticket = Ticket.create(
                customerId,
                "Payment not received",
                "Amount deducted but merchant has not received it.",
                TicketCategory.PAYMENT
        );

        // Act
        Ticket savedTicket = ticketRepository.saveAndFlush(ticket);

        UUID ticketId = savedTicket.getTicketId();

        // Clear the persistence context.
        // This ensures our next read comes from the database.
        entityManager.clear();

        Ticket retrievedTicket = ticketRepository.findById(ticketId)
                .orElseThrow();

        // Assert
        assertThat(retrievedTicket.getTicketId())
                .isEqualTo(ticketId);

        assertThat(retrievedTicket.getCustomerId())
                .isEqualTo(customerId);

        assertThat(retrievedTicket.getSubject())
                .isEqualTo("Payment not received");

        assertThat(retrievedTicket.getCategory())
                .isEqualTo(TicketCategory.PAYMENT);

        assertThat(retrievedTicket.getStatus())
                .isEqualTo(TicketStatus.OPEN);

        assertThat(retrievedTicket.getPriority())
                .isEqualTo(com.ticket.ai_customer_support.ticket.domain.TicketPriority.NORMAL);

        assertThat(retrievedTicket.getCreatedAt()).isNotNull();
        assertThat(retrievedTicket.getUpdatedAt()).isNotNull();
        assertThat(retrievedTicket.getVersion()).isNotNull();
    }

    // --------------------------------------------------
    // 2. Verify enum persistence
    // --------------------------------------------------

    @Test
    void saveTicket_shouldPersistEnumAsString() {

        Ticket ticket = Ticket.create(
                UUID.randomUUID(),
                "Refund not received",
                "Refund has not been credited to my account.",
                TicketCategory.REFUND
        );

        Ticket savedTicket = ticketRepository.saveAndFlush(ticket);

        String storedStatus = jdbcTemplate.queryForObject(
                "SELECT status FROM tickets WHERE ticket_id = ?",
                String.class,
                savedTicket.getTicketId()
        );

        String storedCategory = jdbcTemplate.queryForObject(
                "SELECT category FROM tickets WHERE ticket_id = ?",
                String.class,
                savedTicket.getTicketId()
        );

        assertThat(storedStatus).isEqualTo("OPEN");
        assertThat(storedCategory).isEqualTo("REFUND");
    }

    // --------------------------------------------------
    // 3. Test derived query with pagination
    // --------------------------------------------------

    @Test
    void findByCustomerId_shouldReturnPaginatedCustomerTickets() {

        UUID customerId = UUID.randomUUID();

        UUID anotherCustomerId = UUID.randomUUID();

        // Create three tickets for the same customer.
        for (int i = 1; i <= 3; i++) {

            Ticket ticket = Ticket.create(
                    customerId,
                    "Customer ticket " + i,
                    "Description for customer ticket " + i,
                    TicketCategory.PAYMENT
            );

            ticketRepository.save(ticket);
        }

        // Create one ticket for another customer.
        ticketRepository.save(
                Ticket.create(
                        anotherCustomerId,
                        "Another customer ticket",
                        "Description of another customer ticket",
                        TicketCategory.ACCOUNT
                )
        );

        ticketRepository.flush();

        // Request first page with two records.
        PageRequest pageable = PageRequest.of(
                0,
                2,
                Sort.by(Sort.Direction.DESC, "createdAt")
        );

        Page<Ticket> result =
                ticketRepository.findByCustomerId(customerId, pageable);

        assertThat(result.getContent()).hasSize(2);
        assertThat(result.getTotalElements()).isEqualTo(3);
        assertThat(result.getTotalPages()).isEqualTo(2);
        assertThat(result.isFirst()).isTrue();
        assertThat(result.hasNext()).isTrue();

        assertThat(result.getContent())
                .allMatch(ticket ->
                        ticket.getCustomerId().equals(customerId)
                );
    }

    // --------------------------------------------------
    // 4. Test dynamic Specification
    // --------------------------------------------------

    @Test
    void findAll_shouldApplyAllDynamicFilters() {

        UUID customerId = UUID.randomUUID();
        UUID anotherCustomerId = UUID.randomUUID();

        // OPEN + PAYMENT + requested customer
        ticketRepository.save(
                Ticket.create(
                        customerId,
                        "Payment issue",
                        "Payment deducted but not received.",
                        TicketCategory.PAYMENT
                )
        );

        // IN_PROGRESS + PAYMENT + requested customer
        Ticket inProgressTicket = Ticket.create(
                customerId,
                "Payment investigation",
                "Payment is currently being investigated.",
                TicketCategory.PAYMENT
        );

        inProgressTicket.changeStatus(TicketStatus.IN_PROGRESS);

        ticketRepository.save(inProgressTicket);

        // OPEN + ACCOUNT + requested customer
        ticketRepository.save(
                Ticket.create(
                        customerId,
                        "Account issue",
                        "Unable to access my account.",
                        TicketCategory.ACCOUNT
                )
        );

        // OPEN + PAYMENT + another customer
        ticketRepository.save(
                Ticket.create(
                        anotherCustomerId,
                        "Another payment issue",
                        "Another customer has a payment issue.",
                        TicketCategory.PAYMENT
                )
        );

        ticketRepository.flush();

        var specification = TicketSpecifications.withFilters(
                customerId,
                TicketStatus.OPEN,
                TicketCategory.PAYMENT
        );

        Page<Ticket> result = ticketRepository.findAll(
                specification,
                PageRequest.of(0, 10)
        );

        assertThat(result.getTotalElements()).isEqualTo(1);

        Ticket matchingTicket = result.getContent().get(0);

        assertThat(matchingTicket.getCustomerId()).isEqualTo(customerId);
        assertThat(matchingTicket.getStatus()).isEqualTo(TicketStatus.OPEN);
        assertThat(matchingTicket.getCategory()).isEqualTo(TicketCategory.PAYMENT);
    }

    // --------------------------------------------------
    // 5. Test Specification with optional filters
    // --------------------------------------------------

    @Test
    void findAll_shouldReturnMatchingTicketsWhenSomeFiltersAreMissing() {

        UUID customerId = UUID.randomUUID();

        ticketRepository.save(
                Ticket.create(
                        customerId,
                        "Payment issue",
                        "Payment was deducted but not received.",
                        TicketCategory.PAYMENT
                )
        );

        ticketRepository.save(
                Ticket.create(
                        customerId,
                        "Account issue",
                        "Unable to access my account.",
                        TicketCategory.ACCOUNT
                )
        );

        ticketRepository.save(
                Ticket.create(
                        UUID.randomUUID(),
                        "Another payment issue",
                        "Payment deducted from another account.",
                        TicketCategory.PAYMENT
                )
        );

        ticketRepository.flush();

        // Customer filter is specified, other filters are missing.
        var specification = TicketSpecifications.withFilters(
                customerId,
                null,
                null
        );

        Page<Ticket> result = ticketRepository.findAll(
                specification,
                PageRequest.of(0, 10)
        );

        assertThat(result.getTotalElements()).isEqualTo(2);

        assertThat(result.getContent())
                .allMatch(ticket ->
                        ticket.getCustomerId().equals(customerId)
                );
    }
}
