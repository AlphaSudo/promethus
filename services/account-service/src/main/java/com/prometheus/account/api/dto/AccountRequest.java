package com.prometheus.account.api.dto;

import com.prometheus.account.domain.model.Currency;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

/**
 * Request DTOs for Account API endpoints.
 */
public class AccountRequest {

    /**
     * Request to create a new account.
     */
    public record CreateAccountRequest(
            @NotBlank(message = "Owner ID is required") String ownerId,

            @NotNull(message = "Currency is required") Currency currency,

            @NotBlank(message = "Account type is required") String accountType) {
    }

    /**
     * Request to deposit money.
     */
    public record DepositRequest(
            @NotBlank(message = "Account ID is required") String accountId,

            @NotBlank(message = "Amount is required") String amount,

            @NotNull(message = "Currency is required") Currency currency,

            @NotBlank(message = "Transaction ID is required") String transactionId,

            String description) {
    }

    /**
     * Request to withdraw money.
     */
    public record WithdrawRequest(
            @NotBlank(message = "Account ID is required") String accountId,

            @NotBlank(message = "Amount is required") String amount,

            @NotNull(message = "Currency is required") Currency currency,

            @NotBlank(message = "Transaction ID is required") String transactionId,

            String description) {
    }

    /**
     * Request to transfer money between accounts.
     */
    public record TransferRequest(
            @NotBlank(message = "From account ID is required") String fromAccountId,

            @NotBlank(message = "To account ID is required") String toAccountId,

            @NotBlank(message = "Amount is required") String amount,

            @NotNull(message = "Currency is required") Currency currency,

            @NotBlank(message = "Transaction ID is required") String transactionId,

            String description) {
    }

    /**
     * Request to close an account.
     */
    public record CloseAccountRequest(
            @NotBlank(message = "Reason is required") String reason) {
    }

    /**
     * Request to update account preferences (all fields optional).
     */
    public record UpdateAccountPreferencesRequest(
            String nickname,
            String colorHex,
            Boolean isPrimary,
            java.math.BigDecimal dailyLimit,
            java.math.BigDecimal monthlyLimit) {
    }
}
