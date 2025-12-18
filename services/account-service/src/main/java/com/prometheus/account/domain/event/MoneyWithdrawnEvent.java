package com.prometheus.account.domain.event;

import com.prometheus.account.domain.model.AccountId;
import com.prometheus.account.domain.model.Money;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/**
 * Event raised when money is withdrawn from an account.
 */
public record MoneyWithdrawnEvent(
    UUID eventId,
    Instant occurredAt,
    int version,
    UUID aggregateId,
    BigDecimal amount,
    String currencyCode,
    String transactionId,
    String description
) implements DomainEvent {
    
    public static final int CURRENT_VERSION = 1;
    
    public MoneyWithdrawnEvent {
        Objects.requireNonNull(eventId, "Event ID cannot be null");
        Objects.requireNonNull(occurredAt, "Occurred at cannot be null");
        Objects.requireNonNull(aggregateId, "Aggregate ID cannot be null");
        Objects.requireNonNull(amount, "Amount cannot be null");
        Objects.requireNonNull(currencyCode, "Currency code cannot be null");
        Objects.requireNonNull(transactionId, "Transaction ID cannot be null");
    }
    
    /**
     * Factory method to create a new MoneyWithdrawnEvent.
     */
    public static MoneyWithdrawnEvent create(
            AccountId accountId,
            Money money,
            String transactionId,
            String description) {
        return new MoneyWithdrawnEvent(
            UUID.randomUUID(),
            Instant.now(),
            CURRENT_VERSION,
            accountId.value(),
            money.amount(),
            money.currency().name(),
            transactionId,
            description
        );
    }
    
    public AccountId accountId() {
        return new AccountId(aggregateId);
    }
}
