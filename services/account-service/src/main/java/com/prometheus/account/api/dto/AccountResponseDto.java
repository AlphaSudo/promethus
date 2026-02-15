package com.prometheus.account.api.dto;

import com.prometheus.account.application.service.AccountResponse.AccountSummaryResponse;
import com.prometheus.account.application.service.AccountResponse.*;
import com.prometheus.account.domain.model.AccountStatus;
import com.prometheus.account.domain.model.Currency;

import java.time.Instant;

/**
 * Response DTOs for Account API endpoints.
 * 
 * These are wire-level DTOs optimized for JSON serialization.
 */
public class AccountResponseDto {

    /**
     * Account creation response.
     */
    public record AccountCreatedDto(
            String accountId,
            String ownerId,
            Currency currency,
            String accountType,
            String balance,
            Instant createdAt) {
        public static AccountCreatedDto from(AccountCreatedResponse response) {
            return new AccountCreatedDto(
                    response.accountId(),
                    response.ownerId(),
                    response.currency(),
                    response.accountType(),
                    response.balance().toFormattedString(),
                    response.createdAt());
        }
    }

    /**
     * Deposit response.
     */
    public record DepositDto(
            String accountId,
            String transactionId,
            String depositedAmount,
            String newBalance,
            Instant timestamp) {
        public static DepositDto from(DepositResponse response) {
            return new DepositDto(
                    response.accountId(),
                    response.transactionId(),
                    response.depositedAmount().toFormattedString(),
                    response.newBalance().toFormattedString(),
                    response.timestamp());
        }
    }

    /**
     * Withdrawal response.
     */
    public record WithdrawDto(
            String accountId,
            String transactionId,
            String withdrawnAmount,
            String newBalance,
            Instant timestamp) {
        public static WithdrawDto from(WithdrawResponse response) {
            return new WithdrawDto(
                    response.accountId(),
                    response.transactionId(),
                    response.withdrawnAmount().toFormattedString(),
                    response.newBalance().toFormattedString(),
                    response.timestamp());
        }
    }

    /**
     * Transfer response.
     */
    public record TransferDto(
            String transactionId,
            String fromAccountId,
            String toAccountId,
            String amount,
            String fromNewBalance,
            String toNewBalance,
            Instant timestamp) {
        public static TransferDto from(TransferResponse response) {
            return new TransferDto(
                    response.transactionId(),
                    response.fromAccountId(),
                    response.toAccountId(),
                    response.amount().toFormattedString(),
                    response.fromNewBalance().toFormattedString(),
                    response.toNewBalance().toFormattedString(),
                    response.timestamp());
        }
    }

    /**
     * Balance query response.
     */
    public record BalanceDto(
            String accountId,
            String balance,
            Instant asOf) {
        public static BalanceDto from(BalanceResponse response) {
            return new BalanceDto(
                    response.accountId(),
                    response.balance().toFormattedString(),
                    response.asOf());
        }
    }

    /**
     * Account details response.
     */
    public record AccountDetailsDto(
            String accountId,
            String ownerId,
            Currency currency,
            String accountType,
            AccountStatus status,
            String balance,
            long version) {
        public static AccountDetailsDto from(AccountDetailsResponse response) {
            return new AccountDetailsDto(
                    response.accountId(),
                    response.ownerId(),
                    response.currency(),
                    response.accountType(),
                    response.status(),
                    response.balance().toFormattedString(),
                    response.version());
        }
    }

    /**
     * Transaction entry DTO.
     */
    public record TransactionEntryDto(
            String eventId,
            String type,
            String amount,
            String currency,
            String transactionId,
            String description,
            Instant occurredAt) {
        public static TransactionEntryDto from(TransactionEntryResponse response) {
            return new TransactionEntryDto(
                    response.eventId(),
                    response.type(),
                    response.amount().toPlainString(),
                    response.currency(),
                    response.transactionId(),
                    response.description(),
                    response.occurredAt());
        }
    }

    /**
     * Paginated transaction history DTO.
     */
    public record TransactionHistoryDto(
            String accountId,
            java.util.List<TransactionEntryDto> transactions,
            int page,
            int size,
            long totalElements,
            int totalPages) {
        public static TransactionHistoryDto from(TransactionHistoryResponse response) {
            return new TransactionHistoryDto(
                    response.accountId(),
                    response.transactions().stream()
                            .map(TransactionEntryDto::from)
                            .toList(),
                    response.page(),
                    response.size(),
                    response.totalElements(),
                    response.totalPages());
        }
    }

    /**
     * Account summary with preferences (for list-by-owner).
     */
    public record AccountSummaryDto(
            String accountId,
            String ownerId,
            Currency currency,
            String accountType,
            AccountStatus status,
            String balance,
            long version,
            String nickname,
            String colorHex,
            boolean isPrimary) {
        public static AccountSummaryDto from(AccountSummaryResponse response) {
            return new AccountSummaryDto(
                    response.accountId(),
                    response.ownerId(),
                    response.currency(),
                    response.accountType(),
                    response.status(),
                    response.balance().toFormattedString(),
                    response.version(),
                    response.nickname(),
                    response.colorHex(),
                    response.isPrimary());
        }
    }
}
