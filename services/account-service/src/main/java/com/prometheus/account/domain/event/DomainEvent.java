package com.prometheus.account.domain.event;

import java.time.Instant;
import java.util.UUID;

/**
 * Base interface for all domain events.
 * 
 * Domain events represent facts that happened in the system.
 * They are immutable and contain all information about what occurred.
 */
public sealed interface DomainEvent 
    permits AccountCreatedEvent, MoneyDepositedEvent, MoneyWithdrawnEvent, AccountClosedEvent {
    
    /**
     * Unique identifier for this event instance.
     */
    UUID eventId();
    
    /**
     * When the event occurred.
     */
    Instant occurredAt();
    
    /**
     * Event schema version for backwards compatibility.
     */
    int version();
    
    /**
     * The aggregate ID this event belongs to.
     */
    UUID aggregateId();
    
    /**
     * Event type name for serialization.
     */
    default String eventType() {
        return this.getClass().getSimpleName();
    }
}
