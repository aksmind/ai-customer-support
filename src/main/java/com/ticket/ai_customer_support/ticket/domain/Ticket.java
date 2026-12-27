
package com.ticket.ai_customer_support.ticket.domain;

import com.ticket.ai_customer_support.ticket.domain.exception.InvalidTicketStatusTransitionException;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

@Getter
@Entity
@Table(
        name = "tickets",
        indexes = {
                @Index(
                        name = "idx_tickets_customer_created_at",
                        columnList = "customer_id, created_at"
                ),
                @Index(
                        name = "idx_tickets_status_created_at",
                        columnList = "status, created_at"
                )
        }
)
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Ticket {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "ticket_id", nullable = false, updatable = false)
    private UUID ticketId;

    @Column(name = "customer_id", nullable = false, updatable = false)
    private UUID customerId;

    @Column(name = "subject", nullable = false, length = 150)
    private String subject;

    @Column(name = "description", nullable = false, length = 5000)
    private String description;

    @Enumerated(EnumType.STRING)
    @Column(name = "category", nullable = false, length = 30)
    private TicketCategory category;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 30)
    private TicketStatus status;

    @Enumerated(EnumType.STRING)
    @Column(name = "priority", nullable = false, length = 20)
    private TicketPriority priority;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @Version
    @Column(name = "version", nullable = false)
    private Long version;

    private Ticket(
            UUID customerId,
            String subject,
            String description,
            TicketCategory category
    ) {
        this.customerId = Objects.requireNonNull(customerId);
        this.subject = Objects.requireNonNull(subject);
        this.description = Objects.requireNonNull(description);
        this.category = Objects.requireNonNull(category);

        this.status = TicketStatus.OPEN;
        this.priority = TicketPriority.NORMAL;
    }

    public static Ticket create(
            UUID customerId,
            String subject,
            String description,
            TicketCategory category
    ) {
        return new Ticket(customerId, subject, description, category);
    }

    @PrePersist
    protected void onCreate() {
        Instant now = Instant.now();

        if (createdAt == null) {
            createdAt = now;
        }

        if (updatedAt == null) {
            updatedAt = now;
        }
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = Instant.now();
    }

    public void changeStatus(TicketStatus newStatus) {

        Objects.requireNonNull(newStatus, "New status cannot be null");

        // Repeating the same status is an idempotent operation.
        if (this.status == newStatus) {
            return;
        }

        if (!isTransitionAllowed(newStatus)) {
            throw new InvalidTicketStatusTransitionException(
                    this.status,
                    newStatus
            );
        }

        this.status = newStatus;
    }

    private boolean isTransitionAllowed(TicketStatus newStatus) {

        return switch (this.status) {

            case OPEN ->
                    newStatus == TicketStatus.IN_PROGRESS;

            case IN_PROGRESS ->
                    newStatus == TicketStatus.WAITING_FOR_CUSTOMER
                            || newStatus == TicketStatus.RESOLVED;

            case WAITING_FOR_CUSTOMER ->
                    newStatus == TicketStatus.IN_PROGRESS
                            || newStatus == TicketStatus.RESOLVED;

            case RESOLVED ->
                    newStatus == TicketStatus.IN_PROGRESS
                            || newStatus == TicketStatus.CLOSED;

            case CLOSED -> false;
        };
    }
}
