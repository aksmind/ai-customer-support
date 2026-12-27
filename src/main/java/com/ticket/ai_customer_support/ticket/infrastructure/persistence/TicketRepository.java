
package com.ticket.ai_customer_support.ticket.infrastructure.persistence;

import com.ticket.ai_customer_support.ticket.domain.Ticket;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.util.UUID;

public interface TicketRepository
        extends JpaRepository<Ticket, UUID>,
        JpaSpecificationExecutor<Ticket> {

    Page<Ticket> findByCustomerId(UUID customerId, Pageable pageable);
}
