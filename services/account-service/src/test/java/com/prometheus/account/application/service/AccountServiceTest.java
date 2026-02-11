package com.prometheus.account.application.service;

import com.prometheus.account.application.service.AccountCommand.*;
import com.prometheus.account.application.service.AccountResponse.*;
import com.prometheus.account.domain.event.AccountCreatedEvent;
import com.prometheus.account.domain.event.DomainEvent;
import com.prometheus.account.domain.exception.AccountNotFoundException;
import com.prometheus.account.domain.exception.InsufficientBalanceException;
import com.prometheus.account.domain.model.*;
import com.prometheus.account.infrastructure.repository.BalanceCacheRepository;
import com.prometheus.account.infrastructure.repository.EventStoreRepository;
import com.prometheus.account.infrastructure.service.IdempotencyService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.function.Supplier;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/**
 * Unit tests for AccountService (application layer).
 * 
 * Uses Mockito to mock infrastructure dependencies (EventStoreRepository,
 * BalanceCacheRepository, IdempotencyService) so we test only the
 * orchestration logic, NOT the domain or infrastructure.
 */
@ExtendWith(MockitoExtension.class)
class AccountServiceTest {

    @Mock
    private EventStoreRepository eventStore;

    @Mock
    private BalanceCacheRepository balanceCache;

    @Mock
    private IdempotencyService idempotency;

    @InjectMocks
    private AccountService accountService;

    private final AccountId testAccountId = AccountId.generate();
    private final AccountId otherAccountId = AccountId.generate();

    @Nested
    @DisplayName("Create Account")
    class CreateAccountTests {

        @Test
        @DisplayName("should create account and save to event store")
        void shouldCreateAccountAndSaveToEventStore() {
            // When
            AccountCreatedResponse response = accountService.createAccount(
                    new CreateAccountCommand("owner-123", Currency.USD, "SAVINGS"));

            // Then
            assertThat(response).isNotNull();
            assertThat(response.accountId()).isNotNull();
            assertThat(response.ownerId()).isEqualTo("owner-123");
            assertThat(response.currency()).isEqualTo(Currency.USD);
            assertThat(response.accountType()).isEqualTo("SAVINGS");
            assertThat(response.balance()).isEqualTo(Money.zero(Currency.USD));

            // Verify event store save was called
            ArgumentCaptor<Account> accountCaptor = ArgumentCaptor.forClass(Account.class);
            verify(eventStore).save(accountCaptor.capture());
            Account savedAccount = accountCaptor.getValue();
            assertThat(savedAccount.getOwnerId()).isEqualTo("owner-123");
        }

        @Test
        @DisplayName("should cache initial balance after creation")
        void shouldCacheInitialBalanceAfterCreation() {
            // When
            accountService.createAccount(
                    new CreateAccountCommand("owner-123", Currency.EUR, "CHECKING"));

            // Then
            verify(balanceCache).cache(any(AccountId.class), eq(Money.zero(Currency.EUR)));
        }

        @Test
        @DisplayName("should create account with different currencies")
        void shouldCreateAccountWithDifferentCurrencies() {
            for (Currency currency : Currency.values()) {
                AccountCreatedResponse response = accountService.createAccount(
                        new CreateAccountCommand("owner-" + currency, currency, "SAVINGS"));
                assertThat(response.currency()).isEqualTo(currency);
            }
        }
    }

    @Nested
    @DisplayName("Deposit")
    class DepositTests {

        @Test
        @DisplayName("should deposit money and update balance")
        void shouldDepositMoneyAndUpdateBalance() {
            // Given
            Account loadedAccount = Account.create("owner-123", Currency.USD, "SAVINGS");
            when(eventStore.load(any(AccountId.class))).thenReturn(loadedAccount);
            when(idempotency.executeOnce(anyString(), any())).thenAnswer(invocation -> {
                Supplier<?> supplier = invocation.getArgument(1);
                return supplier.get();
            });

            Money depositAmount = Money.of("500.00", Currency.USD);
            DepositCommand command = new DepositCommand(
                    testAccountId, depositAmount, "tx-001", "Salary");

            // When
            DepositResponse response = accountService.deposit(command);

            // Then
            assertThat(response).isNotNull();
            assertThat(response.transactionId()).isEqualTo("tx-001");
            assertThat(response.depositedAmount()).isEqualTo(depositAmount);
            assertThat(response.newBalance().amount())
                    .isEqualByComparingTo(new BigDecimal("500.00"));

            verify(eventStore).save(any(Account.class));
            verify(balanceCache).cache(any(AccountId.class), any(Money.class));
        }

        @Test
        @DisplayName("should use idempotency service for deposits")
        void shouldUseIdempotencyServiceForDeposits() {
            // Given
            Account loadedAccount = Account.create("owner-123", Currency.USD, "SAVINGS");
            when(eventStore.load(any(AccountId.class))).thenReturn(loadedAccount);
            when(idempotency.executeOnce(eq("tx-001"), any())).thenAnswer(invocation -> {
                Supplier<?> supplier = invocation.getArgument(1);
                return supplier.get();
            });

            // When
            accountService.deposit(new DepositCommand(
                    testAccountId, Money.of("100.00", Currency.USD), "tx-001", "Test"));

            // Then
            verify(idempotency).executeOnce(eq("tx-001"), any());
        }
    }

    @Nested
    @DisplayName("Withdraw")
    class WithdrawTests {

        @Test
        @DisplayName("should withdraw money and update balance")
        void shouldWithdrawMoneyAndUpdateBalance() {
            // Given: Account with 1000 USD balance
            Account loadedAccount = Account.create("owner-123", Currency.USD, "SAVINGS");
            loadedAccount.deposit(Money.of("1000.00", Currency.USD), "initial", "Initial");
            loadedAccount.clearUncommittedEvents();

            when(eventStore.load(any(AccountId.class))).thenReturn(loadedAccount);
            when(idempotency.executeOnce(anyString(), any())).thenAnswer(invocation -> {
                Supplier<?> supplier = invocation.getArgument(1);
                return supplier.get();
            });

            Money withdrawAmount = Money.of("300.00", Currency.USD);
            WithdrawCommand command = new WithdrawCommand(
                    testAccountId, withdrawAmount, "tx-002", "ATM");

            // When
            WithdrawResponse response = accountService.withdraw(command);

            // Then
            assertThat(response).isNotNull();
            assertThat(response.transactionId()).isEqualTo("tx-002");
            assertThat(response.withdrawnAmount()).isEqualTo(withdrawAmount);
            assertThat(response.newBalance().amount())
                    .isEqualByComparingTo(new BigDecimal("700.00"));
        }

        @Test
        @DisplayName("should throw on insufficient balance")
        void shouldThrowOnInsufficientBalance() {
            // Given: Account with 100 USD
            Account loadedAccount = Account.create("owner-123", Currency.USD, "SAVINGS");
            loadedAccount.deposit(Money.of("100.00", Currency.USD), "initial", "Initial");
            loadedAccount.clearUncommittedEvents();

            when(eventStore.load(any(AccountId.class))).thenReturn(loadedAccount);
            when(idempotency.executeOnce(anyString(), any())).thenAnswer(invocation -> {
                Supplier<?> supplier = invocation.getArgument(1);
                return supplier.get();
            });

            WithdrawCommand command = new WithdrawCommand(
                    testAccountId, Money.of("500.00", Currency.USD), "tx-002", "Too much");

            // When/Then
            assertThatThrownBy(() -> accountService.withdraw(command))
                    .isInstanceOf(InsufficientBalanceException.class);
        }
    }

    @Nested
    @DisplayName("Transfer")
    class TransferTests {

        @Test
        @DisplayName("should transfer between accounts")
        void shouldTransferBetweenAccounts() {
            // Given: Source account with 1000 USD, target with 200 USD
            Account sourceAccount = Account.create("owner-1", Currency.USD, "SAVINGS");
            sourceAccount.deposit(Money.of("1000.00", Currency.USD), "init-1", "Initial");
            sourceAccount.clearUncommittedEvents();

            Account targetAccount = Account.create("owner-2", Currency.USD, "CHECKING");
            targetAccount.deposit(Money.of("200.00", Currency.USD), "init-2", "Initial");
            targetAccount.clearUncommittedEvents();

            when(eventStore.load(any(AccountId.class)))
                    .thenReturn(sourceAccount)
                    .thenReturn(targetAccount);
            when(idempotency.executeOnce(anyString(), any())).thenAnswer(invocation -> {
                Supplier<?> supplier = invocation.getArgument(1);
                return supplier.get();
            });

            TransferCommand command = new TransferCommand(
                    testAccountId, otherAccountId,
                    Money.of("250.00", Currency.USD),
                    "tx-transfer-001", "Payment for services");

            // When
            TransferResponse response = accountService.transfer(command);

            // Then
            assertThat(response.transactionId()).isEqualTo("tx-transfer-001");
            assertThat(response.fromNewBalance().amount())
                    .isEqualByComparingTo(new BigDecimal("750.00"));
            assertThat(response.toNewBalance().amount())
                    .isEqualByComparingTo(new BigDecimal("450.00"));

            // Verify both accounts were saved
            verify(eventStore, times(2)).save(any(Account.class));
            // Verify both caches were updated
            verify(balanceCache, times(2)).cache(any(AccountId.class), any(Money.class));
        }

        @Test
        @DisplayName("should fail transfer when source has insufficient funds")
        void shouldFailTransferWhenSourceHasInsufficientFunds() {
            // Given: Source with only 50 USD
            Account sourceAccount = Account.create("owner-1", Currency.USD, "SAVINGS");
            sourceAccount.deposit(Money.of("50.00", Currency.USD), "init-1", "Initial");
            sourceAccount.clearUncommittedEvents();

            Account targetAccount = Account.create("owner-2", Currency.USD, "CHECKING");
            targetAccount.clearUncommittedEvents();

            when(eventStore.load(any(AccountId.class)))
                    .thenReturn(sourceAccount)
                    .thenReturn(targetAccount);
            when(idempotency.executeOnce(anyString(), any())).thenAnswer(invocation -> {
                Supplier<?> supplier = invocation.getArgument(1);
                return supplier.get();
            });

            TransferCommand command = new TransferCommand(
                    testAccountId, otherAccountId,
                    Money.of("100.00", Currency.USD),
                    "tx-transfer-002", "Too much");

            // When/Then
            assertThatThrownBy(() -> accountService.transfer(command))
                    .isInstanceOf(InsufficientBalanceException.class);
        }
    }

    @Nested
    @DisplayName("Get Balance")
    class GetBalanceTests {

        @Test
        @DisplayName("should return cached balance when available")
        void shouldReturnCachedBalanceWhenAvailable() {
            // Given
            Money cachedBalance = Money.of("500.00", Currency.USD);
            when(balanceCache.getBalance(testAccountId)).thenReturn(Optional.of(cachedBalance));

            // When
            BalanceResponse response = accountService.getBalance(testAccountId);

            // Then
            assertThat(response.balance()).isEqualTo(cachedBalance);
            assertThat(response.accountId()).isEqualTo(testAccountId.toString());

            // Should NOT touch event store
            verify(eventStore, never()).load(any());
        }

        @Test
        @DisplayName("should fall back to event store on cache miss")
        void shouldFallBackToEventStoreOnCacheMiss() {
            // Given
            when(balanceCache.getBalance(testAccountId)).thenReturn(Optional.empty());

            Account account = Account.create("owner-123", Currency.USD, "SAVINGS");
            account.deposit(Money.of("300.00", Currency.USD), "tx-001", "Init");
            account.clearUncommittedEvents();
            when(eventStore.load(testAccountId)).thenReturn(account);

            // When
            BalanceResponse response = accountService.getBalance(testAccountId);

            // Then
            assertThat(response.balance().amount())
                    .isEqualByComparingTo(new BigDecimal("300.00"));

            // Should update cache after miss
            verify(balanceCache).cache(eq(testAccountId), any(Money.class));
        }
    }

    @Nested
    @DisplayName("Get Balance At Time")
    class GetBalanceAtTimeTests {

        @Test
        @DisplayName("should return balance at specific time")
        void shouldReturnBalanceAtSpecificTime() {
            // Given
            AccountId accountId = testAccountId;
            Instant asOf = Instant.now();
            List<DomainEvent> events = List.of(
                    AccountCreatedEvent.create(accountId, "owner", Currency.USD, "SAVINGS"));
            when(eventStore.loadEventsUntil(accountId, asOf)).thenReturn(events);

            // When
            BalanceResponse response = accountService.getBalanceAtTime(accountId, asOf);

            // Then
            assertThat(response.balance()).isEqualTo(Money.zero(Currency.USD));
            assertThat(response.asOf()).isEqualTo(asOf);
        }

        @Test
        @DisplayName("should throw when no events found for time travel query")
        void shouldThrowWhenNoEventsFound() {
            // Given
            when(eventStore.loadEventsUntil(any(), any())).thenReturn(List.of());

            // When/Then
            assertThatThrownBy(() -> accountService.getBalanceAtTime(testAccountId, Instant.now()))
                    .isInstanceOf(AccountNotFoundException.class);
        }
    }

    @Nested
    @DisplayName("Get Account Details")
    class GetAccountDetailsTests {

        @Test
        @DisplayName("should return full account details")
        void shouldReturnFullAccountDetails() {
            // Given
            Account account = Account.create("owner-123", Currency.EUR, "CHECKING");
            account.deposit(Money.of("750.00", Currency.EUR), "tx-001", "Deposit");
            account.clearUncommittedEvents();

            when(eventStore.load(testAccountId)).thenReturn(account);

            // When
            AccountDetailsResponse response = accountService.getAccountDetails(testAccountId);

            // Then
            assertThat(response.ownerId()).isEqualTo("owner-123");
            assertThat(response.currency()).isEqualTo(Currency.EUR);
            assertThat(response.accountType()).isEqualTo("CHECKING");
            assertThat(response.status()).isEqualTo(AccountStatus.ACTIVE);
            assertThat(response.balance().amount())
                    .isEqualByComparingTo(new BigDecimal("750.00"));
            assertThat(response.version()).isEqualTo(2); // create + deposit
        }

        @Test
        @DisplayName("should throw when account not found")
        void shouldThrowWhenAccountNotFound() {
            // Given
            when(eventStore.load(testAccountId)).thenThrow(new AccountNotFoundException(testAccountId));

            // When/Then
            assertThatThrownBy(() -> accountService.getAccountDetails(testAccountId))
                    .isInstanceOf(AccountNotFoundException.class);
        }
    }

    @Nested
    @DisplayName("Account Exists")
    class AccountExistsTests {

        @Test
        @DisplayName("should return true when account exists")
        void shouldReturnTrueWhenAccountExists() {
            when(eventStore.exists(testAccountId)).thenReturn(true);

            assertThat(accountService.accountExists(testAccountId)).isTrue();
        }

        @Test
        @DisplayName("should return false when account does not exist")
        void shouldReturnFalseWhenAccountDoesNotExist() {
            when(eventStore.exists(testAccountId)).thenReturn(false);

            assertThat(accountService.accountExists(testAccountId)).isFalse();
        }
    }
}
