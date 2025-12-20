package com.prometheus.account.domain.model;

import com.prometheus.account.domain.event.*;
import com.prometheus.account.domain.exception.*;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.*;

/**
 * Unit tests for Account aggregate.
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
            // When
            Account account = Account.create("owner-123", Currency.USD, "SAVINGS");
            
            // Then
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
            // When
            Account account = Account.create("owner-123", Currency.EUR, "CHECKING");
            
            // Then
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
    }
    
    @Nested
    @DisplayName("Deposit Operations")
    class DepositOperations {
        
        @Test
        @DisplayName("should increase balance on deposit")
        void shouldIncreaseBalanceOnDeposit() {
            // Given
            Account account = Account.create("owner-123", Currency.USD, "SAVINGS");
            account.clearUncommittedEvents();
            Money depositAmount = Money.of("100.00", Currency.USD);
            
            // When
            account.deposit(depositAmount, "tx-001", "Salary");
            
            // Then
            assertThat(account.getBalance().amount())
                .isEqualByComparingTo(new BigDecimal("100.00"));
        }
        
        @Test
        @DisplayName("should emit MoneyDepositedEvent")
        void shouldEmitMoneyDepositedEvent() {
            // Given
            Account account = Account.create("owner-123", Currency.USD, "SAVINGS");
            account.clearUncommittedEvents();
            
            // When
            account.deposit(Money.of("50.00", Currency.USD), "tx-001", "Gift");
            
            // Then
            assertThat(account.getUncommittedEvents()).hasSize(1);
            
            MoneyDepositedEvent event = (MoneyDepositedEvent) account.getUncommittedEvents().get(0);
            assertThat(event.amount()).isEqualByComparingTo(new BigDecimal("50.00"));
            assertThat(event.transactionId()).isEqualTo("tx-001");
            assertThat(event.description()).isEqualTo("Gift");
        }
        
        @Test
        @DisplayName("should accumulate multiple deposits")
        void shouldAccumulateMultipleDeposits() {
            // Given
            Account account = Account.create("owner-123", Currency.USD, "SAVINGS");
            
            // When
            account.deposit(Money.of("100.00", Currency.USD), "tx-001", "First");
            account.deposit(Money.of("50.00", Currency.USD), "tx-002", "Second");
            account.deposit(Money.of("25.00", Currency.USD), "tx-003", "Third");
            
            // Then
            assertThat(account.getBalance().amount())
                .isEqualByComparingTo(new BigDecimal("175.00"));
            assertThat(account.getVersion()).isEqualTo(4); // 1 create + 3 deposits
        }
        
        @Test
        @DisplayName("should reject zero deposit")
        void shouldRejectZeroDeposit() {
            Account account = Account.create("owner-123", Currency.USD, "SAVINGS");
            
            assertThatThrownBy(() -> 
                account.deposit(Money.zero(Currency.USD), "tx-001", "Nothing")
            ).isInstanceOf(InvalidAmountException.class);
        }
        
        @Test
        @DisplayName("should reject different currency deposit")
        void shouldRejectDifferentCurrencyDeposit() {
            Account account = Account.create("owner-123", Currency.USD, "SAVINGS");
            
            assertThatThrownBy(() -> 
                account.deposit(Money.of("100.00", Currency.EUR), "tx-001", "Wrong currency")
            ).isInstanceOf(CurrencyMismatchException.class);
        }
    }
    
    @Nested
    @DisplayName("Withdrawal Operations")
    class WithdrawalOperations {
        
        @Test
        @DisplayName("should decrease balance on withdrawal")
        void shouldDecreaseBalanceOnWithdrawal() {
            // Given
            Account account = Account.create("owner-123", Currency.USD, "SAVINGS");
            account.deposit(Money.of("100.00", Currency.USD), "tx-001", "Initial");
            account.clearUncommittedEvents();
            
            // When
            account.withdraw(Money.of("30.00", Currency.USD), "tx-002", "ATM");
            
            // Then
            assertThat(account.getBalance().amount())
                .isEqualByComparingTo(new BigDecimal("70.00"));
        }
        
        @Test
        @DisplayName("should emit MoneyWithdrawnEvent")
        void shouldEmitMoneyWithdrawnEvent() {
            // Given
            Account account = Account.create("owner-123", Currency.USD, "SAVINGS");
            account.deposit(Money.of("100.00", Currency.USD), "tx-001", "Initial");
            account.clearUncommittedEvents();
            
            // When
            account.withdraw(Money.of("25.00", Currency.USD), "tx-002", "Food");
            
            // Then
            assertThat(account.getUncommittedEvents()).hasSize(1);
            
            MoneyWithdrawnEvent event = (MoneyWithdrawnEvent) account.getUncommittedEvents().get(0);
            assertThat(event.amount()).isEqualByComparingTo(new BigDecimal("25.00"));
            assertThat(event.transactionId()).isEqualTo("tx-002");
        }
        
        @Test
        @DisplayName("should reject withdrawal exceeding balance")
        void shouldRejectWithdrawalExceedingBalance() {
            // Given
            Account account = Account.create("owner-123", Currency.USD, "SAVINGS");
            account.deposit(Money.of("100.00", Currency.USD), "tx-001", "Initial");
            
            // When/Then
            assertThatThrownBy(() -> 
                account.withdraw(Money.of("150.00", Currency.USD), "tx-002", "Too much")
            ).isInstanceOf(InsufficientBalanceException.class)
             .hasMessageContaining("100.00")
             .hasMessageContaining("150.00");
        }
        
        @Test
        @DisplayName("should allow full balance withdrawal")
        void shouldAllowFullBalanceWithdrawal() {
            // Given
            Account account = Account.create("owner-123", Currency.USD, "SAVINGS");
            account.deposit(Money.of("100.00", Currency.USD), "tx-001", "Initial");
            
            // When
            account.withdraw(Money.of("100.00", Currency.USD), "tx-002", "All");
            
            // Then
            assertThat(account.getBalance()).isEqualTo(Money.zero(Currency.USD));
        }
    }
    
    @Nested
    @DisplayName("Event Sourcing Reconstitution")
    class EventSourcingReconstitution {
        
        @Test
        @DisplayName("should reconstitute account from events")
        void shouldReconstituteAccountFromEvents() {
            // Given: Events that happened
            AccountId accountId = AccountId.generate();
            List<DomainEvent> events = List.of(
                AccountCreatedEvent.create(accountId, "owner-123", Currency.USD, "SAVINGS"),
                MoneyDepositedEvent.create(accountId, Money.of("1000.00", Currency.USD), "tx-001", "Salary"),
                MoneyWithdrawnEvent.create(accountId, Money.of("200.00", Currency.USD), "tx-002", "Rent"),
                MoneyDepositedEvent.create(accountId, Money.of("50.00", Currency.USD), "tx-003", "Refund")
            );
            
            // When
            Account account = Account.reconstitute(events);
            
            // Then
            assertThat(account.getId()).isEqualTo(accountId);
            assertThat(account.getBalance().amount())
                .isEqualByComparingTo(new BigDecimal("850.00")); // 1000 - 200 + 50
            assertThat(account.getVersion()).isEqualTo(4);
            assertThat(account.getUncommittedEvents()).isEmpty(); // Historical events
        }
        
        @Test
        @DisplayName("should reject empty event list")
        void shouldRejectEmptyEventList() {
            assertThatThrownBy(() -> Account.reconstitute(List.of()))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("empty");
        }
    }
    
    @Nested
    @DisplayName("Account Status")
    class AccountStatusTests {
        
        @Test
        @DisplayName("should reject operations on closed account")
        void shouldRejectOperationsOnClosedAccount() {
            // Given: Account closed
            AccountId accountId = AccountId.generate();
            List<DomainEvent> events = List.of(
                AccountCreatedEvent.create(accountId, "owner-123", Currency.USD, "SAVINGS"),
                AccountClosedEvent.create(accountId, "User request")
            );
            Account account = Account.reconstitute(events);
            
            // When/Then
            assertThat(account.getStatus()).isEqualTo(AccountStatus.CLOSED);
            
            assertThatThrownBy(() -> 
                account.deposit(Money.of("100.00", Currency.USD), "tx-001", "Too late")
            ).isInstanceOf(AccountNotActiveException.class);
        }
    }
}
