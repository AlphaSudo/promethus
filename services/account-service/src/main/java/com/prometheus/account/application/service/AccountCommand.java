package com.prometheus.account.application.service;

import com.prometheus.account.domain.model.AccountId;
import com.prometheus.account.domain.model.Currency;
import com.prometheus.account.domain.model.Money;

/**
 * Commands for Account operations.
 * 
 * Commands represent intentions to perform actions.
 * They are validated and converted to events by the aggregate.
 */
public sealed interface AccountCommand {

    /**
     * Command to create a new account.
     */
    record CreateAccountCommand(
            String ownerId,
            Currency currency,
            String accountType) implements AccountCommand {
        public CreateAccountCommand {
            if (ownerId == null || ownerId.isBlank()) {
                throw new IllegalArgumentException("Owner ID is required");
            }
            if (currency == null) {
                throw new IllegalArgumentException("Currency is required");
            }
            if (accountType == null || accountType.isBlank()) {
                throw new IllegalArgumentException("Account type is required");
            }
        }
    }

    /**
     * Command to deposit money into an account.
     */
    record DepositCommand(
            AccountId accountId,
            Money amount,
            String transactionId,
            String description) implements AccountCommand {
        public DepositCommand {
            if (accountId == null) {
                throw new IllegalArgumentException("Account ID is required");
            }
            if (amount == null || !amount.isPositive()) {
                throw new IllegalArgumentException("Amount must be positive");
            }
            if (transactionId == null || transactionId.isBlank()) {
                throw new IllegalArgumentException("Transaction ID is required");
            }
        }
    }

    /**
     * Command to withdraw money from an account.
     */
    record WithdrawCommand(
            AccountId accountId,
            Money amount,
            String transactionId,
            String description) implements AccountCommand {
        public WithdrawCommand {
            if (accountId == null) {
                throw new IllegalArgumentException("Account ID is required");
            }
            if (amount == null || !amount.isPositive()) {
                throw new IllegalArgumentException("Amount must be positive");
            }
            if (transactionId == null || transactionId.isBlank()) {
                throw new IllegalArgumentException("Transaction ID is required");
            }
        }
    }

    /**
     * Command to transfer money between accounts.
     */
    record TransferCommand(
            AccountId fromAccountId,
            AccountId toAccountId,
            Money amount,
            String transactionId,
            String description) implements AccountCommand {
        public TransferCommand {
            if (fromAccountId == null) {
                throw new IllegalArgumentException("From account ID is required");
            }
            if (toAccountId == null) {
                throw new IllegalArgumentException("To account ID is required");
            }
            if (fromAccountId.equals(toAccountId)) {
                throw new IllegalArgumentException("Cannot transfer to same account");
            }
            if (amount == null || !amount.isPositive()) {
                throw new IllegalArgumentException("Amount must be positive");
            }
            if (transactionId == null || transactionId.isBlank()) {
                throw new IllegalArgumentException("Transaction ID is required");
            }
        }
    }

    /**
     * Command to close an account.
     */
    record CloseAccountCommand(
            AccountId accountId,
            String reason) implements AccountCommand {
        public CloseAccountCommand {
            if (accountId == null) {
                throw new IllegalArgumentException("Account ID is required");
            }
            if (reason == null || reason.isBlank()) {
                throw new IllegalArgumentException("Reason is required");
            }
        }
    }

    /**
     * Command to update account display preferences (nickname, color, is_primary).
     */
    record UpdateAccountPreferencesCommand(
            AccountId accountId,
            String ownerId,
            String nickname,
            String colorHex,
            Boolean isPrimary,
            java.math.BigDecimal dailyLimit,
            java.math.BigDecimal monthlyLimit) implements AccountCommand {
    }
}
