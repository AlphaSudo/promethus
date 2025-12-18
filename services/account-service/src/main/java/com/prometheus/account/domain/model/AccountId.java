package com.prometheus.account.domain.model;

import java.util.Objects;
import java.util.UUID;

/**
 * AccountId Value Object - Unique identifier for an account.
 * 
 * Immutable and defined by its value.
 */
public record AccountId(UUID value) {
    
    public AccountId {
        Objects.requireNonNull(value, "Account ID cannot be null");
    }
    
    /**
     * Generate a new unique AccountId.
     */
    public static AccountId generate() {
        return new AccountId(UUID.randomUUID());
    }
    
    /**
     * Create AccountId from string representation.
     */
    public static AccountId from(String value) {
        Objects.requireNonNull(value, "Account ID string cannot be null");
        return new AccountId(UUID.fromString(value));
    }
    
    @Override
    public String toString() {
        return value.toString();
    }
}
