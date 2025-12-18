package com.prometheus.account.domain.event;

import com.prometheus.account.domain.model.AccountId;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/**
 * Event raised when an account is closed.
 */
public record AccountClosedEvent(
    UUID eventId,
    Instant occurredAt,
    int version,
    UUID aggregateId,
    String reason
) implements DomainEvent {
    
    public static final int CURRENT_VERSION = 1;
    
    public AccountClosedEvent {
        Objects.requireNonNull(eventId, "Event ID cannot be null");
        Objects.requireNonNull(occurredAt, "Occurred at cannot be null");
        Objects.requireNonNull(aggregateId, "Aggregate ID cannot be null");
        Objects.requireNonNull(reason, "Reason cannot be null");
    }
    
    /**
     * Factory method to create a new AccountClosedEvent.
     */
    public static AccountClosedEvent create(AccountId accountId, String reason) {
        return new AccountClosedEvent(
            UUID.randomUUID(),
            Instant.now(),
            CURRENT_VERSION,
            accountId.value(),
            reason
        );
    }
    
    public AccountId accountId() {
        return new AccountId(aggregateId);
    }
}
