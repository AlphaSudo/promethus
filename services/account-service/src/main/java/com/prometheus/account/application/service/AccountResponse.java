package com.prometheus.account.application.service;

import com.prometheus.account.domain.model.AccountStatus;
import com.prometheus.account.domain.model.Currency;
import com.prometheus.account.domain.model.Money;

import java.time.Instant;

/**
 * Response DTOs for Account operations.
 */
public sealed interface AccountResponse {

        /**
         * Response after creating an account.
         */
        record AccountCreatedResponse(
                        String accountId,
                        String ownerId,
                        Currency currency,
                        String accountType,
                        Money balance,
                        Instant createdAt) implements AccountResponse {
        }

        /**
         * Response after a deposit operation.
         */
        record DepositResponse(
                        String accountId,
                        String transactionId,
                        Money depositedAmount,
                        Money newBalance,
                        Instant timestamp) implements AccountResponse {
        }

        /**
         * Response after a withdrawal operation.
         */
        record WithdrawResponse(
                        String accountId,
                        String transactionId,
                        Money withdrawnAmount,
                        Money newBalance,
                        Instant timestamp) implements AccountResponse {
        }

        /**
         * Response after a transfer operation.
         */
        record TransferResponse(
                        String transactionId,
                        String fromAccountId,
                        String toAccountId,
                        Money amount,
                        Money fromNewBalance,
                        Money toNewBalance,
                        Instant timestamp) implements AccountResponse {
        }

        /**
         * Response for balance query.
         */
        record BalanceResponse(
                        String accountId,
                        Money balance,
                        Instant asOf) implements AccountResponse {
        }

        /**
         * Full account details response.
         */
        record AccountDetailsResponse(
                        String accountId,
                        String ownerId,
                        Currency currency,
                        String accountType,
                        AccountStatus status,
                        Money balance,
                        long version) implements AccountResponse {
        }

        /**
         * A single transaction entry in the history.
         */
        record TransactionEntryResponse(
                        String eventId,
                        String type,
                        java.math.BigDecimal amount,
                        String currency,
                        String transactionId,
                        String description,
                        Instant occurredAt) implements AccountResponse {
        }

        /**
         * Paginated transaction history response.
         */
        record TransactionHistoryResponse(
                        String accountId,
                        java.util.List<TransactionEntryResponse> transactions,
                        int page,
                        int size,
                        long totalElements,
                        int totalPages) implements AccountResponse {
        }

        /**
         * Account summary with preferences (for list-by-owner).
         */
        record AccountSummaryResponse(
                        String accountId,
                        String ownerId,
                        Currency currency,
                        String accountType,
                        AccountStatus status,
                        Money balance,
                        long version,
                        String nickname,
                        String colorHex,
                        boolean isPrimary) implements AccountResponse {
        }
}
