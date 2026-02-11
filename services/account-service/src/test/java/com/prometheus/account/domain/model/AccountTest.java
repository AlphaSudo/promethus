package com.prometheus.account.domain.model;

import com.prometheus.account.domain.event.*;
import com.prometheus.account.domain.exception.*;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.*;

/**
 * Comprehensive unit tests for Account aggregate.
 * 
 * These tests run WITHOUT any framework or database.
 * Pure domain logic testing!
 */
class AccountTest {

    @Nested
    @DisplayName("Account Creation")
    class AccountCreation {

        @Test
        @DisplayName("should create account with zero balance")
        void shouldCreateAccountWithZeroBalance() {
            Account account = Account.create("owner-123", Currency.USD, "SAVINGS");

            assertThat(account.getId()).isNotNull();
            assertThat(account.getOwnerId()).isEqualTo("owner-123");
            assertThat(account.getCurrency()).isEqualTo(Currency.USD);
            assertThat(account.getAccountType()).isEqualTo("SAVINGS");
            assertThat(account.getStatus()).isEqualTo(AccountStatus.ACTIVE);
            assertThat(account.getBalance()).isEqualTo(Money.zero(Currency.USD));
            assertThat(account.getVersion()).isEqualTo(1);
        }

        @Test
        @DisplayName("should emit AccountCreatedEvent")
        void shouldEmitAccountCreatedEvent() {
            Account account = Account.create("owner-123", Currency.EUR, "CHECKING");

            assertThat(account.getUncommittedEvents()).hasSize(1);
            assertThat(account.getUncommittedEvents().get(0))
                    .isInstanceOf(AccountCreatedEvent.class);

            AccountCreatedEvent event = (AccountCreatedEvent) account.getUncommittedEvents().get(0);
            assertThat(event.ownerId()).isEqualTo("owner-123");
            assertThat(event.currency()).isEqualTo(Currency.EUR);
            assertThat(event.accountType()).isEqualTo("CHECKING");
        }

        @Test
        @DisplayName("should reject null owner ID")
        void shouldRejectNullOwnerId() {
            assertThatThrownBy(() -> Account.create(null, Currency.USD, "SAVINGS"))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessageContaining("Owner ID");
        }

        @Test
        @DisplayName("should reject blank owner ID")
        void shouldRejectBlankOwnerId() {
            assertThatThrownBy(() -> Account.create("  ", Currency.USD, "SAVINGS"))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessageContaining("Owner ID");
        }

        @Test
        @DisplayName("should reject null currency")
        void shouldRejectNullCurrency() {
            assertThatThrownBy(() -> Account.create("owner-123", null, "SAVINGS"))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessageContaining("Currency");
        }

        @Test
        @DisplayName("should reject null account type")
        void shouldRejectNullAccountType() {
            assertThatThrownBy(() -> Account.create("owner-123", Currency.USD, null))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessageContaining("Account type");
        }

        @Test
        @DisplayName("should reject blank account type")
        void shouldRejectBlankAccountType() {
            assertThatThrownBy(() -> Account.create("owner-123", Currency.USD, ""))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessageContaining("Account type");
        }

        @Test
        @DisplayName("should generate unique IDs for different accounts")
        void shouldGenerateUniqueIds() {
            Account a1 = Account.create("owner-1", Currency.USD, "SAVINGS");
            Account a2 = Account.create("owner-2", Currency.EUR, "CHECKING");

            assertThat(a1.getId()).isNotEqualTo(a2.getId());
        }

        @Test
        @DisplayName("should support all account types")
        void shouldSupportAllAccountTypes() {
            Account savings = Account.create("owner", Currency.USD, "SAVINGS");
            Account checking = Account.create("owner", Currency.USD, "CHECKING");
            Account business = Account.create("owner", Currency.USD, "BUSINESS");

            assertThat(savings.getAccountType()).isEqualTo("SAVINGS");
            assertThat(checking.getAccountType()).isEqualTo("CHECKING");
            assertThat(business.getAccountType()).isEqualTo("BUSINESS");
        }

        @Test
        @DisplayName("should support all currencies")
        void shouldSupportAllCurrencies() {
            for (Currency currency : Currency.values()) {
                Account account = Account.create("owner", currency, "SAVINGS");
                assertThat(account.getCurrency()).isEqualTo(currency);
                assertThat(account.getBalance()).isEqualTo(Money.zero(currency));
            }
        }
    }

    @Nested
    @DisplayName("Deposit Operations")
    class DepositOperations {

        @Test
        @DisplayName("should increase balance on deposit")
        void shouldIncreaseBalanceOnDeposit() {
            Account account = Account.create("owner-123", Currency.USD, "SAVINGS");
            account.clearUncommittedEvents();
            Money depositAmount = Money.of("100.00", Currency.USD);

            account.deposit(depositAmount, "tx-001", "Salary");

            assertThat(account.getBalance().amount())
                    .isEqualByComparingTo(new BigDecimal("100.00"));
        }

        @Test
        @DisplayName("should emit MoneyDepositedEvent")
        void shouldEmitMoneyDepositedEvent() {
            Account account = Account.create("owner-123", Currency.USD, "SAVINGS");
            account.clearUncommittedEvents();

            account.deposit(Money.of("50.00", Currency.USD), "tx-001", "Gift");

            assertThat(account.getUncommittedEvents()).hasSize(1);

            MoneyDepositedEvent event = (MoneyDepositedEvent) account.getUncommittedEvents().get(0);
            assertThat(event.amount()).isEqualByComparingTo(new BigDecimal("50.00"));
            assertThat(event.transactionId()).isEqualTo("tx-001");
            assertThat(event.description()).isEqualTo("Gift");
        }

        @Test
        @DisplayName("should accumulate multiple deposits")
        void shouldAccumulateMultipleDeposits() {
            Account account = Account.create("owner-123", Currency.USD, "SAVINGS");

            account.deposit(Money.of("100.00", Currency.USD), "tx-001", "First");
            account.deposit(Money.of("50.00", Currency.USD), "tx-002", "Second");
            account.deposit(Money.of("25.00", Currency.USD), "tx-003", "Third");

            assertThat(account.getBalance().amount())
                    .isEqualByComparingTo(new BigDecimal("175.00"));
            assertThat(account.getVersion()).isEqualTo(4); // 1 create + 3 deposits
        }

        @Test
        @DisplayName("should reject zero deposit")
        void shouldRejectZeroDeposit() {
            Account account = Account.create("owner-123", Currency.USD, "SAVINGS");

            assertThatThrownBy(() -> account.deposit(Money.zero(Currency.USD), "tx-001", "Nothing"))
                    .isInstanceOf(InvalidAmountException.class);
        }

        @Test
        @DisplayName("should reject negative deposit")
        void shouldRejectNegativeDeposit() {
            Account account = Account.create("owner-123", Currency.USD, "SAVINGS");

            assertThatThrownBy(() -> account.deposit(Money.of("-50.00", Currency.USD), "tx-001", "Negative"))
                    .isInstanceOf(InvalidAmountException.class);
        }

        @Test
        @DisplayName("should reject different currency deposit")
        void shouldRejectDifferentCurrencyDeposit() {
            Account account = Account.create("owner-123", Currency.USD, "SAVINGS");

            assertThatThrownBy(() -> account.deposit(Money.of("100.00", Currency.EUR), "tx-001", "Wrong currency"))
                    .isInstanceOf(CurrencyMismatchException.class);
        }

        @Test
        @DisplayName("should handle large deposits")
        void shouldHandleLargeDeposits() {
            Account account = Account.create("owner-123", Currency.USD, "SAVINGS");

            account.deposit(Money.of("999999999.99", Currency.USD), "tx-001", "Whale deposit");

            assertThat(account.getBalance().amount())
                    .isEqualByComparingTo(new BigDecimal("999999999.99"));
        }

        @Test
        @DisplayName("should handle small cent deposits")
        void shouldHandleSmallCentDeposits() {
            Account account = Account.create("owner-123", Currency.USD, "SAVINGS");

            account.deposit(Money.of("0.01", Currency.USD), "tx-001", "Penny");

            assertThat(account.getBalance().amount())
                    .isEqualByComparingTo(new BigDecimal("0.01"));
        }

        @Test
        @DisplayName("should record correct event data for Euro deposits")
        void shouldRecordCorrectEventDataForEuroDeposits() {
            Account account = Account.create("owner-123", Currency.EUR, "CHECKING");
            account.clearUncommittedEvents();

            account.deposit(Money.of("250.00", Currency.EUR), "tx-eur-001", "Euro deposit");

            MoneyDepositedEvent event = (MoneyDepositedEvent) account.getUncommittedEvents().get(0);
            assertThat(event.currencyCode()).isEqualTo("EUR");
        }
    }

    @Nested
    @DisplayName("Withdrawal Operations")
    class WithdrawalOperations {

        @Test
        @DisplayName("should decrease balance on withdrawal")
        void shouldDecreaseBalanceOnWithdrawal() {
            Account account = Account.create("owner-123", Currency.USD, "SAVINGS");
            account.deposit(Money.of("100.00", Currency.USD), "tx-001", "Initial");
            account.clearUncommittedEvents();

            account.withdraw(Money.of("30.00", Currency.USD), "tx-002", "ATM");

            assertThat(account.getBalance().amount())
                    .isEqualByComparingTo(new BigDecimal("70.00"));
        }

        @Test
        @DisplayName("should emit MoneyWithdrawnEvent")
        void shouldEmitMoneyWithdrawnEvent() {
            Account account = Account.create("owner-123", Currency.USD, "SAVINGS");
            account.deposit(Money.of("100.00", Currency.USD), "tx-001", "Initial");
            account.clearUncommittedEvents();

            account.withdraw(Money.of("25.00", Currency.USD), "tx-002", "Food");

            assertThat(account.getUncommittedEvents()).hasSize(1);

            MoneyWithdrawnEvent event = (MoneyWithdrawnEvent) account.getUncommittedEvents().get(0);
            assertThat(event.amount()).isEqualByComparingTo(new BigDecimal("25.00"));
            assertThat(event.transactionId()).isEqualTo("tx-002");
        }

        @Test
        @DisplayName("should reject withdrawal exceeding balance")
        void shouldRejectWithdrawalExceedingBalance() {
            Account account = Account.create("owner-123", Currency.USD, "SAVINGS");
            account.deposit(Money.of("100.00", Currency.USD), "tx-001", "Initial");

            assertThatThrownBy(() -> account.withdraw(Money.of("150.00", Currency.USD), "tx-002", "Too much"))
                    .isInstanceOf(InsufficientBalanceException.class)
                    .hasMessageContaining("100.00")
                    .hasMessageContaining("150.00");
        }

        @Test
        @DisplayName("should allow full balance withdrawal")
        void shouldAllowFullBalanceWithdrawal() {
            Account account = Account.create("owner-123", Currency.USD, "SAVINGS");
            account.deposit(Money.of("100.00", Currency.USD), "tx-001", "Initial");

            account.withdraw(Money.of("100.00", Currency.USD), "tx-002", "All");

            assertThat(account.getBalance()).isEqualTo(Money.zero(Currency.USD));
        }

        @Test
        @DisplayName("should reject zero withdrawal")
        void shouldRejectZeroWithdrawal() {
            Account account = Account.create("owner-123", Currency.USD, "SAVINGS");
            account.deposit(Money.of("100.00", Currency.USD), "tx-001", "Initial");

            assertThatThrownBy(() -> account.withdraw(Money.zero(Currency.USD), "tx-002", "Zero"))
                    .isInstanceOf(InvalidAmountException.class);
        }

        @Test
        @DisplayName("should reject different currency withdrawal")
        void shouldRejectDifferentCurrencyWithdrawal() {
            Account account = Account.create("owner-123", Currency.USD, "SAVINGS");
            account.deposit(Money.of("100.00", Currency.USD), "tx-001", "Initial");

            assertThatThrownBy(() -> account.withdraw(Money.of("50.00", Currency.EUR), "tx-002", "Wrong currency"))
                    .isInstanceOf(CurrencyMismatchException.class);
        }

        @Test
        @DisplayName("should handle multiple sequential withdrawals")
        void shouldHandleMultipleSequentialWithdrawals() {
            Account account = Account.create("owner-123", Currency.USD, "SAVINGS");
            account.deposit(Money.of("1000.00", Currency.USD), "tx-001", "Initial");

            account.withdraw(Money.of("100.00", Currency.USD), "tx-002", "First");
            account.withdraw(Money.of("200.00", Currency.USD), "tx-003", "Second");
            account.withdraw(Money.of("300.00", Currency.USD), "tx-004", "Third");

            assertThat(account.getBalance().amount())
                    .isEqualByComparingTo(new BigDecimal("400.00"));
            assertThat(account.getVersion()).isEqualTo(5); // create + deposit + 3 withdrawals
        }

        @Test
        @DisplayName("should fail on penny overdraft")
        void shouldFailOnPennyOverdraft() {
            Account account = Account.create("owner-123", Currency.USD, "SAVINGS");
            account.deposit(Money.of("100.00", Currency.USD), "tx-001", "Initial");

            assertThatThrownBy(() -> account.withdraw(Money.of("100.01", Currency.USD), "tx-002", "One penny too much"))
                    .isInstanceOf(InsufficientBalanceException.class);
        }
    }

    @Nested
    @DisplayName("Account Closing")
    class AccountClosing {

        @Test
        @DisplayName("should close account with zero balance")
        void shouldCloseAccountWithZeroBalance() {
            Account account = Account.create("owner-123", Currency.USD, "SAVINGS");

            account.close("Customer request");

            assertThat(account.getStatus()).isEqualTo(AccountStatus.CLOSED);
        }

        @Test
        @DisplayName("should emit AccountClosedEvent")
        void shouldEmitAccountClosedEvent() {
            Account account = Account.create("owner-123", Currency.USD, "SAVINGS");
            account.clearUncommittedEvents();

            account.close("No longer needed");

            assertThat(account.getUncommittedEvents()).hasSize(1);
            assertThat(account.getUncommittedEvents().get(0))
                    .isInstanceOf(AccountClosedEvent.class);

            AccountClosedEvent event = (AccountClosedEvent) account.getUncommittedEvents().get(0);
            assertThat(event.reason()).isEqualTo("No longer needed");
        }

        @Test
        @DisplayName("should reject closing account with positive balance")
        void shouldRejectClosingAccountWithPositiveBalance() {
            Account account = Account.create("owner-123", Currency.USD, "SAVINGS");
            account.deposit(Money.of("100.00", Currency.USD), "tx-001", "Balance");

            assertThatThrownBy(() -> account.close("Want to close"))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessageContaining("non-zero balance");
        }

        @Test
        @DisplayName("should reject closing already-closed account")
        void shouldRejectClosingAlreadyClosedAccount() {
            Account account = Account.create("owner-123", Currency.USD, "SAVINGS");
            account.close("First close");

            assertThatThrownBy(() -> account.close("Second close"))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessageContaining("already closed");
        }

        @Test
        @DisplayName("should reject deposit on closed account")
        void shouldRejectDepositOnClosedAccount() {
            Account account = Account.create("owner-123", Currency.USD, "SAVINGS");
            account.close("Closed");

            assertThatThrownBy(() -> account.deposit(Money.of("100.00", Currency.USD), "tx-001", "Too late"))
                    .isInstanceOf(AccountNotActiveException.class);
        }

        @Test
        @DisplayName("should reject withdrawal on closed account")
        void shouldRejectWithdrawalOnClosedAccount() {
            // Need to close account that once had a balance then withdrew it
            Account account = Account.create("owner-123", Currency.USD, "SAVINGS");
            account.close("Closed");

            assertThatThrownBy(() -> account.withdraw(Money.of("1.00", Currency.USD), "tx-001", "Too late"))
                    .isInstanceOf(AccountNotActiveException.class);
        }
    }

    @Nested
    @DisplayName("Event Sourcing Reconstitution")
    class EventSourcingReconstitution {

        @Test
        @DisplayName("should reconstitute account from events")
        void shouldReconstituteAccountFromEvents() {
            AccountId accountId = AccountId.generate();
            List<DomainEvent> events = List.of(
                    AccountCreatedEvent.create(accountId, "owner-123", Currency.USD, "SAVINGS"),
                    MoneyDepositedEvent.create(accountId, Money.of("1000.00", Currency.USD), "tx-001", "Salary"),
                    MoneyWithdrawnEvent.create(accountId, Money.of("200.00", Currency.USD), "tx-002", "Rent"),
                    MoneyDepositedEvent.create(accountId, Money.of("50.00", Currency.USD), "tx-003", "Refund"));

            Account account = Account.reconstitute(events);

            assertThat(account.getId()).isEqualTo(accountId);
            assertThat(account.getBalance().amount())
                    .isEqualByComparingTo(new BigDecimal("850.00")); // 1000 - 200 + 50
            assertThat(account.getVersion()).isEqualTo(4);
            assertThat(account.getUncommittedEvents()).isEmpty();
        }

        @Test
        @DisplayName("should reject empty event list")
        void shouldRejectEmptyEventList() {
            assertThatThrownBy(() -> Account.reconstitute(List.of()))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessageContaining("empty");
        }

        @Test
        @DisplayName("should reject null event list")
        void shouldRejectNullEventList() {
            assertThatThrownBy(() -> Account.reconstitute(null))
                    .isInstanceOf(IllegalArgumentException.class);
        }

        @Test
        @DisplayName("should reconstitute closed account")
        void shouldReconstituteClosedAccount() {
            AccountId accountId = AccountId.generate();
            List<DomainEvent> events = List.of(
                    AccountCreatedEvent.create(accountId, "owner-123", Currency.USD, "SAVINGS"),
                    AccountClosedEvent.create(accountId, "User request"));

            Account account = Account.reconstitute(events);

            assertThat(account.getStatus()).isEqualTo(AccountStatus.CLOSED);
            assertThat(account.getBalance()).isEqualTo(Money.zero(Currency.USD));
        }

        @Test
        @DisplayName("reconstituted account should allow new operations")
        void reconstitutedAccountShouldAllowNewOperations() {
            AccountId accountId = AccountId.generate();
            List<DomainEvent> events = List.of(
                    AccountCreatedEvent.create(accountId, "owner-123", Currency.USD, "SAVINGS"),
                    MoneyDepositedEvent.create(accountId, Money.of("500.00", Currency.USD), "tx-001", "Init"));

            Account account = Account.reconstitute(events);
            assertThat(account.getUncommittedEvents()).isEmpty();

            // Now perform a new operation
            account.deposit(Money.of("100.00", Currency.USD), "tx-002", "New deposit");

            assertThat(account.getBalance().amount())
                    .isEqualByComparingTo(new BigDecimal("600.00"));
            assertThat(account.getUncommittedEvents()).hasSize(1);
            assertThat(account.getVersion()).isEqualTo(3);
        }

        @Test
        @DisplayName("clearing uncommitted events should not affect state")
        void clearingUncommittedEventsShouldNotAffectState() {
            Account account = Account.create("owner-123", Currency.USD, "SAVINGS");
            account.deposit(Money.of("100.00", Currency.USD), "tx-001", "Dep");

            assertThat(account.getUncommittedEvents()).hasSize(2); // create + deposit

            account.clearUncommittedEvents();

            assertThat(account.getUncommittedEvents()).isEmpty();
            assertThat(account.getBalance().amount())
                    .isEqualByComparingTo(new BigDecimal("100.00"));
            assertThat(account.getVersion()).isEqualTo(2);
        }
    }

    @Nested
    @DisplayName("Account Status Transitions")
    class AccountStatusTests {

        @Test
        @DisplayName("should reject operations on closed account")
        void shouldRejectOperationsOnClosedAccount() {
            AccountId accountId = AccountId.generate();
            List<DomainEvent> events = List.of(
                    AccountCreatedEvent.create(accountId, "owner-123", Currency.USD, "SAVINGS"),
                    AccountClosedEvent.create(accountId, "User request"));
            Account account = Account.reconstitute(events);

            assertThat(account.getStatus()).isEqualTo(AccountStatus.CLOSED);

            assertThatThrownBy(() -> account.deposit(Money.of("100.00", Currency.USD), "tx-001", "Too late"))
                    .isInstanceOf(AccountNotActiveException.class);
        }

        @Test
        @DisplayName("new account should be active")
        void newAccountShouldBeActive() {
            Account account = Account.create("owner", Currency.USD, "SAVINGS");
            assertThat(account.getStatus()).isEqualTo(AccountStatus.ACTIVE);
        }
    }

    @Nested
    @DisplayName("Complex Scenarios")
    class ComplexScenarios {

        @Test
        @DisplayName("should handle deposit-withdraw-deposit-withdraw cycle")
        void shouldHandleDepositWithdrawCycle() {
            Account account = Account.create("owner-123", Currency.USD, "SAVINGS");

            account.deposit(Money.of("1000.00", Currency.USD), "tx-001", "Salary");
            account.withdraw(Money.of("300.00", Currency.USD), "tx-002", "Rent");
            account.deposit(Money.of("50.00", Currency.USD), "tx-003", "Cashback");
            account.withdraw(Money.of("150.00", Currency.USD), "tx-004", "Groceries");

            assertThat(account.getBalance().amount())
                    .isEqualByComparingTo(new BigDecimal("600.00"));
            assertThat(account.getVersion()).isEqualTo(5); // 1 create + 4 operations
            assertThat(account.getUncommittedEvents()).hasSize(5);
        }

        @Test
        @DisplayName("should handle withdraw to zero then deposit")
        void shouldHandleWithdrawToZeroThenDeposit() {
            Account account = Account.create("owner-123", Currency.USD, "SAVINGS");

            account.deposit(Money.of("100.00", Currency.USD), "tx-001", "Init");
            account.withdraw(Money.of("100.00", Currency.USD), "tx-002", "Drain");

            assertThat(account.getBalance().isZero()).isTrue();

            account.deposit(Money.of("50.00", Currency.USD), "tx-003", "Refill");

            assertThat(account.getBalance().amount())
                    .isEqualByComparingTo(new BigDecimal("50.00"));
        }

        @Test
        @DisplayName("should maintain correct version through many operations")
        void shouldMaintainCorrectVersionThroughManyOperations() {
            Account account = Account.create("owner-123", Currency.USD, "SAVINGS");

            for (int i = 1; i <= 100; i++) {
                account.deposit(Money.of("1.00", Currency.USD), "tx-" + i, "Deposit " + i);
            }

            assertThat(account.getVersion()).isEqualTo(101); // 1 create + 100 deposits
            assertThat(account.getBalance().amount())
                    .isEqualByComparingTo(new BigDecimal("100.00"));
        }

        @Test
        @DisplayName("should close after withdrawing entire balance")
        void shouldCloseAfterWithdrawingEntireBalance() {
            Account account = Account.create("owner-123", Currency.USD, "SAVINGS");
            account.deposit(Money.of("500.00", Currency.USD), "tx-001", "Init");
            account.withdraw(Money.of("500.00", Currency.USD), "tx-002", "Drain");
            account.close("No longer needed");

            assertThat(account.getStatus()).isEqualTo(AccountStatus.CLOSED);
            assertThat(account.getBalance().isZero()).isTrue();
        }
    }

    @Nested
    @DisplayName("Uncommitted Events Management")
    class UncommittedEventsManagement {

        @Test
        @DisplayName("should return unmodifiable list")
        void shouldReturnUnmodifiableList() {
            Account account = Account.create("owner-123", Currency.USD, "SAVINGS");

            var events = account.getUncommittedEvents();

            assertThatThrownBy(() -> events.add(null))
                    .isInstanceOf(UnsupportedOperationException.class);
        }

        @Test
        @DisplayName("should track all events in order")
        void shouldTrackAllEventsInOrder() {
            Account account = Account.create("owner-123", Currency.USD, "SAVINGS");
            account.deposit(Money.of("100.00", Currency.USD), "tx-001", "Dep");
            account.withdraw(Money.of("30.00", Currency.USD), "tx-002", "Wdr");

            var events = account.getUncommittedEvents();

            assertThat(events).hasSize(3);
            assertThat(events.get(0)).isInstanceOf(AccountCreatedEvent.class);
            assertThat(events.get(1)).isInstanceOf(MoneyDepositedEvent.class);
            assertThat(events.get(2)).isInstanceOf(MoneyWithdrawnEvent.class);
        }
    }
}
