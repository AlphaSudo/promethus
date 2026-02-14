package com.prometheus.account.domain.model;

/**
 * Account types with different business rules.
 *
 * CHECKING - standard account, unlimited transactions.
 * SAVINGS - allows deposits freely but withdrawals are limited
 * to a maximum number per statement cycle and require
 * a minimum balance to remain in the account.
 */
public enum AccountType {
    CHECKING,
    SAVINGS;

    /** Minimum balance for SAVINGS accounts */
    public static final java.math.BigDecimal SAVINGS_MIN_BALANCE = java.math.BigDecimal.valueOf(100);

    /** Maximum withdrawals per month for SAVINGS (Regulation D inspired) */
    public static final int SAVINGS_MAX_WITHDRAWALS_PER_MONTH = 6;

    /**
     * Parse from string, case insensitive.
     */
    public static AccountType fromString(String value) {
        if (value == null || value.isBlank()) {
            return CHECKING; // default
        }
        try {
            return AccountType.valueOf(value.toUpperCase());
        } catch (IllegalArgumentException e) {
            return CHECKING; // fallback
        }
    }
}
