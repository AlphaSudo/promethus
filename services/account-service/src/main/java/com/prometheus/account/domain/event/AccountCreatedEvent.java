package com.prometheus.account.domain.event;

import com.prometheus.account.domain.model.AccountId;
import com.prometheus.account.domain.model.Currency;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/**
 * Event raised when a new account is created.
 */
public record AccountCreatedEvent(
    UUID eventId,
    Instant occurredAt,
    int version,
    UUID aggregateId,
    String ownerId,
    Currency currency,
    String accountType
) implements DomainEvent {
    
    public static final int CURRENT_VERSION = 1;
    
    public AccountCreatedEvent {
        Objects.requireNonNull(eventId, "Event ID cannot be null");
        Objects.requireNonNull(occurredAt, "Occurred at cannot be null");
        Objects.requireNonNull(aggregateId, "Aggregate ID cannot be null");
        Objects.requireNonNull(ownerId, "Owner ID cannot be null");
        Objects.requireNonNull(currency, "Currency cannot be null");
        Objects.requireNonNull(accountType, "Account type cannot be null");
    }
    
    /**
     * Factory method to create a new AccountCreatedEvent.
     */
    public static AccountCreatedEvent create(
            AccountId accountId,
            String ownerId,
            Currency currency,
            String accountType) {
        return new AccountCreatedEvent(
            UUID.randomUUID(),
            Instant.now(),
            CURRENT_VERSION,
            accountId.value(),
            ownerId,
            currency,
            accountType
        );
    }
    
    public AccountId accountId() {
        return new AccountId(aggregateId);
    }
}
