package com.prometheus.account.application.service;

import com.prometheus.account.application.service.AccountCommand.*;
import com.prometheus.account.domain.model.AccountId;
import com.prometheus.account.domain.model.Currency;
import com.prometheus.account.domain.model.Money;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.*;

/**
 * Unit tests for Account command validation.
 * 
 * Commands validate inputs eagerly in their compact constructors.
 * These tests ensure all validation rules are enforced.
 */
class AccountCommandTest {

    private final AccountId accountId = AccountId.generate();
    private final AccountId otherAccountId = AccountId.generate();
    private final Money validAmount = Money.of("100.00", Currency.USD);

    @Nested
    @DisplayName("CreateAccountCommand")
    class CreateAccountCommandTests {

        @Test
        @DisplayName("should create valid command")
        void shouldCreateValidCommand() {
            var command = new CreateAccountCommand("owner-123", Currency.USD, "SAVINGS");

            assertThat(command.ownerId()).isEqualTo("owner-123");
            assertThat(command.currency()).isEqualTo(Currency.USD);
            assertThat(command.accountType()).isEqualTo("SAVINGS");
        }

        @Test
        @DisplayName("should reject null owner ID")
        void shouldRejectNullOwnerId() {
            assertThatThrownBy(() -> new CreateAccountCommand(null, Currency.USD, "SAVINGS"))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessageContaining("Owner ID");
        }

        @Test
        @DisplayName("should reject blank owner ID")
        void shouldRejectBlankOwnerId() {
            assertThatThrownBy(() -> new CreateAccountCommand("", Currency.USD, "SAVINGS"))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessageContaining("Owner ID");
        }

        @Test
        @DisplayName("should reject whitespace-only owner ID")
        void shouldRejectWhitespaceOnlyOwnerId() {
            assertThatThrownBy(() -> new CreateAccountCommand("   ", Currency.USD, "SAVINGS"))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessageContaining("Owner ID");
        }

        @Test
        @DisplayName("should reject null currency")
        void shouldRejectNullCurrency() {
            assertThatThrownBy(() -> new CreateAccountCommand("owner", null, "SAVINGS"))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessageContaining("Currency");
        }

        @Test
        @DisplayName("should reject null account type")
        void shouldRejectNullAccountType() {
            assertThatThrownBy(() -> new CreateAccountCommand("owner", Currency.USD, null))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessageContaining("Account type");
        }

        @Test
        @DisplayName("should reject blank account type")
        void shouldRejectBlankAccountType() {
            assertThatThrownBy(() -> new CreateAccountCommand("owner", Currency.USD, ""))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessageContaining("Account type");
        }
    }

    @Nested
    @DisplayName("DepositCommand")
    class DepositCommandTests {

        @Test
        @DisplayName("should create valid deposit command")
        void shouldCreateValidDepositCommand() {
            var command = new DepositCommand(accountId, validAmount, "tx-001", "Salary");

            assertThat(command.accountId()).isEqualTo(accountId);
            assertThat(command.amount()).isEqualTo(validAmount);
            assertThat(command.transactionId()).isEqualTo("tx-001");
            assertThat(command.description()).isEqualTo("Salary");
        }

        @Test
        @DisplayName("should allow null description")
        void shouldAllowNullDescription() {
            var command = new DepositCommand(accountId, validAmount, "tx-001", null);
            assertThat(command.description()).isNull();
        }

        @Test
        @DisplayName("should reject null account ID")
        void shouldRejectNullAccountId() {
            assertThatThrownBy(() -> new DepositCommand(null, validAmount, "tx-001", "desc"))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessageContaining("Account ID");
        }

        @Test
        @DisplayName("should reject null amount")
        void shouldRejectNullAmount() {
            assertThatThrownBy(() -> new DepositCommand(accountId, null, "tx-001", "desc"))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessageContaining("Amount must be positive");
        }

        @Test
        @DisplayName("should reject zero amount")
        void shouldRejectZeroAmount() {
            assertThatThrownBy(() -> new DepositCommand(accountId, Money.zero(Currency.USD), "tx-001", "desc"))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessageContaining("Amount must be positive");
        }

        @Test
        @DisplayName("should reject negative amount")
        void shouldRejectNegativeAmount() {
            Money negativeAmount = Money.of("-10.00", Currency.USD);
            assertThatThrownBy(() -> new DepositCommand(accountId, negativeAmount, "tx-001", "desc"))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessageContaining("Amount must be positive");
        }

        @Test
        @DisplayName("should reject null transaction ID")
        void shouldRejectNullTransactionId() {
            assertThatThrownBy(() -> new DepositCommand(accountId, validAmount, null, "desc"))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessageContaining("Transaction ID");
        }

        @Test
        @DisplayName("should reject blank transaction ID")
        void shouldRejectBlankTransactionId() {
            assertThatThrownBy(() -> new DepositCommand(accountId, validAmount, " ", "desc"))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessageContaining("Transaction ID");
        }
    }

    @Nested
    @DisplayName("WithdrawCommand")
    class WithdrawCommandTests {

        @Test
        @DisplayName("should create valid withdraw command")
        void shouldCreateValidWithdrawCommand() {
            var command = new WithdrawCommand(accountId, validAmount, "tx-001", "ATM");

            assertThat(command.accountId()).isEqualTo(accountId);
            assertThat(command.amount()).isEqualTo(validAmount);
            assertThat(command.transactionId()).isEqualTo("tx-001");
        }

        @Test
        @DisplayName("should reject null account ID")
        void shouldRejectNullAccountId() {
            assertThatThrownBy(() -> new WithdrawCommand(null, validAmount, "tx-001", "desc"))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessageContaining("Account ID");
        }

        @Test
        @DisplayName("should reject zero amount")
        void shouldRejectZeroAmount() {
            assertThatThrownBy(() -> new WithdrawCommand(accountId, Money.zero(Currency.USD), "tx-001", "desc"))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessageContaining("Amount must be positive");
        }

        @Test
        @DisplayName("should reject blank transaction ID")
        void shouldRejectBlankTransactionId() {
            assertThatThrownBy(() -> new WithdrawCommand(accountId, validAmount, "", "desc"))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessageContaining("Transaction ID");
        }
    }

    @Nested
    @DisplayName("TransferCommand")
    class TransferCommandTests {

        @Test
        @DisplayName("should create valid transfer command")
        void shouldCreateValidTransferCommand() {
            var command = new TransferCommand(
                    accountId, otherAccountId, validAmount, "tx-001", "Payment");

            assertThat(command.fromAccountId()).isEqualTo(accountId);
            assertThat(command.toAccountId()).isEqualTo(otherAccountId);
            assertThat(command.amount()).isEqualTo(validAmount);
            assertThat(command.transactionId()).isEqualTo("tx-001");
        }

        @Test
        @DisplayName("should reject null from account ID")
        void shouldRejectNullFromAccountId() {
            assertThatThrownBy(() -> new TransferCommand(
                    null, otherAccountId, validAmount, "tx-001", "desc")).isInstanceOf(IllegalArgumentException.class)
                    .hasMessageContaining("From account ID");
        }

        @Test
        @DisplayName("should reject null to account ID")
        void shouldRejectNullToAccountId() {
            assertThatThrownBy(() -> new TransferCommand(
                    accountId, null, validAmount, "tx-001", "desc")).isInstanceOf(IllegalArgumentException.class)
                    .hasMessageContaining("To account ID");
        }

        @Test
        @DisplayName("should reject transfer to same account")
        void shouldRejectTransferToSameAccount() {
            assertThatThrownBy(() -> new TransferCommand(
                    accountId, accountId, validAmount, "tx-001", "desc")).isInstanceOf(IllegalArgumentException.class)
                    .hasMessageContaining("same account");
        }

        @Test
        @DisplayName("should reject null amount")
        void shouldRejectNullAmount() {
            assertThatThrownBy(() -> new TransferCommand(
                    accountId, otherAccountId, null, "tx-001", "desc")).isInstanceOf(IllegalArgumentException.class)
                    .hasMessageContaining("Amount must be positive");
        }

        @Test
        @DisplayName("should reject zero amount")
        void shouldRejectZeroAmount() {
            assertThatThrownBy(() -> new TransferCommand(
                    accountId, otherAccountId, Money.zero(Currency.USD), "tx-001", "desc"))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessageContaining("Amount must be positive");
        }

        @Test
        @DisplayName("should reject blank transaction ID")
        void shouldRejectBlankTransactionId() {
            assertThatThrownBy(() -> new TransferCommand(
                    accountId, otherAccountId, validAmount, " ", "desc")).isInstanceOf(IllegalArgumentException.class)
                    .hasMessageContaining("Transaction ID");
        }
    }

    @Nested
    @DisplayName("CloseAccountCommand")
    class CloseAccountCommandTests {

        @Test
        @DisplayName("should create valid close command")
        void shouldCreateValidCloseCommand() {
            var command = new CloseAccountCommand(accountId, "Customer request");

            assertThat(command.accountId()).isEqualTo(accountId);
            assertThat(command.reason()).isEqualTo("Customer request");
        }

        @Test
        @DisplayName("should reject null account ID")
        void shouldRejectNullAccountId() {
            assertThatThrownBy(() -> new CloseAccountCommand(null, "reason"))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessageContaining("Account ID");
        }

        @Test
        @DisplayName("should reject null reason")
        void shouldRejectNullReason() {
            assertThatThrownBy(() -> new CloseAccountCommand(accountId, null))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessageContaining("Reason");
        }

        @Test
        @DisplayName("should reject blank reason")
        void shouldRejectBlankReason() {
            assertThatThrownBy(() -> new CloseAccountCommand(accountId, ""))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessageContaining("Reason");
        }
    }
}
