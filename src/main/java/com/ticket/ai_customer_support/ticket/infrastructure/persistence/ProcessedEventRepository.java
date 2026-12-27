package com.ticket.ai_customer_support.ticket.infrastructure.persistence;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.UUID;

public interface ProcessedEventRepository
        extends JpaRepository<ProcessedEvent, UUID> {

    @Modifying(flushAutomatically = true)
    @Query(value = """
            INSERT INTO processed_events (
                event_id,
                event_type,
                processed_at
            )
            VALUES (
                :eventId,
                :eventType,
                CURRENT_TIMESTAMP
            )
            ON CONFLICT (event_id) DO NOTHING
            """, nativeQuery = true)
    int claimEvent(
            @Param("eventId") UUID eventId,
            @Param("eventType") String eventType
    );
}