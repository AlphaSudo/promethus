package com.prometheus.account.api.dto;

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
        Instant createdAt
    ) {
        public static AccountCreatedDto from(AccountCreatedResponse response) {
            return new AccountCreatedDto(
                response.accountId(),
                response.ownerId(),
                response.currency(),
                response.accountType(),
                response.balance().toFormattedString(),
                response.createdAt()
            );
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
        Instant timestamp
    ) {
        public static DepositDto from(DepositResponse response) {
            return new DepositDto(
                response.accountId(),
                response.transactionId(),
                response.depositedAmount().toFormattedString(),
                response.newBalance().toFormattedString(),
                response.timestamp()
            );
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
        Instant timestamp
    ) {
        public static WithdrawDto from(WithdrawResponse response) {
            return new WithdrawDto(
                response.accountId(),
                response.transactionId(),
                response.withdrawnAmount().toFormattedString(),
                response.newBalance().toFormattedString(),
                response.timestamp()
            );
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
        Instant timestamp
    ) {
        public static TransferDto from(TransferResponse response) {
            return new TransferDto(
                response.transactionId(),
                response.fromAccountId(),
                response.toAccountId(),
                response.amount().toFormattedString(),
                response.fromNewBalance().toFormattedString(),
                response.toNewBalance().toFormattedString(),
                response.timestamp()
            );
        }
    }
    
    /**
     * Balance query response.
     */
    public record BalanceDto(
        String accountId,
        String balance,
        Instant asOf
    ) {
        public static BalanceDto from(BalanceResponse response) {
            return new BalanceDto(
                response.accountId(),
                response.balance().toFormattedString(),
                response.asOf()
            );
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
        long version
    ) {
        public static AccountDetailsDto from(AccountDetailsResponse response) {
            return new AccountDetailsDto(
                response.accountId(),
                response.ownerId(),
                response.currency(),
                response.accountType(),
                response.status(),
                response.balance().toFormattedString(),
                response.version()
            );
        }
    }
}
