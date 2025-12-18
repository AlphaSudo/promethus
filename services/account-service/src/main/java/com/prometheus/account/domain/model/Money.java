package com.prometheus.account.domain.model;

import com.prometheus.account.domain.exception.CurrencyMismatchException;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Objects;

/**
 * Money Value Object - Represents monetary amounts with currency.
 * 
 * Immutable and provides safe arithmetic operations.
 * Uses BigDecimal for precise financial calculations.
 */
public record Money(BigDecimal amount, Currency currency) {
    
    public Money {
        Objects.requireNonNull(amount, "Amount cannot be null");
        Objects.requireNonNull(currency, "Currency cannot be null");
        
        // Validate scale matches currency decimal places
        if (amount.scale() > currency.getDecimalPlaces()) {
            throw new IllegalArgumentException(
                String.format("Amount scale (%d) exceeds currency decimal places (%d)",
                    amount.scale(), currency.getDecimalPlaces())
            );
        }
    }
    
    /**
     * Create Money with proper scale for currency.
     */
    public static Money of(BigDecimal amount, Currency currency) {
        Objects.requireNonNull(amount, "Amount cannot be null");
        Objects.requireNonNull(currency, "Currency cannot be null");
        
        BigDecimal scaledAmount = amount.setScale(
            currency.getDecimalPlaces(), 
            RoundingMode.HALF_UP
        );
        return new Money(scaledAmount, currency);
    }
    
    /**
     * Create Money from string amount.
     */
    public static Money of(String amount, Currency currency) {
        return of(new BigDecimal(amount), currency);
    }
    
    /**
     * Create zero Money for a currency.
     */
    public static Money zero(Currency currency) {
        return of(BigDecimal.ZERO, currency);
    }
    
    /**
     * Add two Money amounts (must be same currency).
     */
    public Money add(Money other) {
        validateSameCurrency(other);
        return new Money(this.amount.add(other.amount), this.currency);
    }
    
    /**
     * Subtract Money amount (must be same currency).
     */
    public Money subtract(Money other) {
        validateSameCurrency(other);
        return new Money(this.amount.subtract(other.amount), this.currency);
    }
    
    /**
     * Multiply by a factor.
     */
    public Money multiply(BigDecimal factor) {
        return Money.of(this.amount.multiply(factor), this.currency);
    }
    
    /**
     * Check if amount is zero.
     */
    public boolean isZero() {
        return amount.compareTo(BigDecimal.ZERO) == 0;
    }
    
    /**
     * Check if amount is negative.
     */
    public boolean isNegative() {
        return amount.compareTo(BigDecimal.ZERO) < 0;
    }
    
    /**
     * Check if amount is positive.
     */
    public boolean isPositive() {
        return amount.compareTo(BigDecimal.ZERO) > 0;
    }
    
    /**
     * Check if this amount is greater than another.
     */
    public boolean isGreaterThan(Money other) {
        validateSameCurrency(other);
        return this.amount.compareTo(other.amount) > 0;
    }
    
    /**
     * Check if this amount is greater than or equal to another.
     */
    public boolean isGreaterThanOrEqual(Money other) {
        validateSameCurrency(other);
        return this.amount.compareTo(other.amount) >= 0;
    }
    
    /**
     * Check if this amount is less than another.
     */
    public boolean isLessThan(Money other) {
        validateSameCurrency(other);
        return this.amount.compareTo(other.amount) < 0;
    }
    
    /**
     * Get absolute value.
     */
    public Money abs() {
        return new Money(amount.abs(), currency);
    }
    
    /**
     * Negate the amount.
     */
    public Money negate() {
        return new Money(amount.negate(), currency);
    }
    
    private void validateSameCurrency(Money other) {
        if (!this.currency.equals(other.currency)) {
            throw new CurrencyMismatchException(
                String.format("Cannot operate on different currencies: %s vs %s",
                    this.currency, other.currency)
            );
        }
    }
    
    @Override
    public String toString() {
        return currency.getSymbol() + amount.toPlainString();
    }
    
    /**
     * Format with currency code (e.g., "100.00 USD").
     */
    public String toFormattedString() {
        return amount.toPlainString() + " " + currency.name();
    }
}
