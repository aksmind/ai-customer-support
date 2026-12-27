package com.ticket.ai_customer_support.ticket.infrastructure.persistence;

import com.ticket.ai_customer_support.config.AbstractIntegrationTest;
import com.ticket.ai_customer_support.ticket.domain.Ticket;
import com.ticket.ai_customer_support.ticket.domain.TicketCategory;
import com.ticket.ai_customer_support.ticket.domain.TicketStatus;

import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityManagerFactory;
import jakarta.persistence.OptimisticLockException;
import jakarta.persistence.PersistenceContext;

import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DataJpaTest
@AutoConfigureTestDatabase(
        replace = AutoConfigureTestDatabase.Replace.NONE
)
class TicketOptimisticLockingTest extends AbstractIntegrationTest {

    @PersistenceContext
    private EntityManager entityManager;

    @Autowired
    private PlatformTransactionManager transactionManager;

    @Test
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    void shouldPreventUpdatingTicketWithStaleVersion() {

        TransactionTemplate transactionTemplate =
                new TransactionTemplate(transactionManager);

        // Step 1: Create a ticket and commit it.
        UUID customerId = UUID.randomUUID();

        Ticket ticket = Ticket.create(
                customerId,
                "Payment issue",
                "Payment was deducted but not received.",
                TicketCategory.PAYMENT
        );

        UUID ticketId = transactionTemplate.execute(status -> {
            entityManager.persist(ticket);
            entityManager.flush();

            return ticket.getTicketId();
        });

        assertThat(ticketId).isNotNull();

        // Step 2: Agent A reads the ticket in transaction A.
        Ticket agentA = transactionTemplate.execute(status ->
                entityManager.find(Ticket.class, ticketId)
        );

        // Step 3: Agent B reads the same ticket in transaction B.
        Ticket agentB = transactionTemplate.execute(status ->
                entityManager.find(Ticket.class, ticketId)
        );

        // Both agents have read version 0.
        assertThat(agentA.getVersion()).isEqualTo(0L);
        assertThat(agentB.getVersion()).isEqualTo(0L);

        // Step 4: Agent A updates and commits.
        agentA.changeStatus(TicketStatus.IN_PROGRESS);

        Ticket updatedAgentA = transactionTemplate.execute(status -> {

            // merge() returns a new managed instance.
            Ticket managedAgentA = entityManager.merge(agentA);

            entityManager.flush();

            return managedAgentA;
        });

// Verify the version on the managed instance returned by merge().
        assertThat(updatedAgentA.getVersion()).isEqualTo(1L);

        // Step 5: Agent B attempts to update its stale copy.
        agentB.changeStatus(TicketStatus.IN_PROGRESS);

        assertThatThrownBy(() ->
                transactionTemplate.executeWithoutResult(status -> {
                    entityManager.merge(agentB);
                    entityManager.flush();
                })
        ).isInstanceOfAny(
                OptimisticLockException.class,
                ObjectOptimisticLockingFailureException.class
        );
    }
}