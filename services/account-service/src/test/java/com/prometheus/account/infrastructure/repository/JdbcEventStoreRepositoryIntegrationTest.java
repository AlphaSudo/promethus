package com.prometheus.account.infrastructure.repository;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.prometheus.account.domain.event.*;
import com.prometheus.account.domain.exception.AccountNotFoundException;
import com.prometheus.account.domain.model.*;
import org.junit.jupiter.api.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.time.Instant;
import java.util.ConcurrentModificationException;
import java.util.List;

import static org.assertj.core.api.Assertions.*;

/**
 * Integration tests for JdbcEventStoreRepository using Testcontainers.
 * 
 * Spins up a real PostgreSQL container to test actual database interactions:
 * - Event persistence and retrieval
 * - Optimistic concurrency control
 * - Time-travel queries
 * - Event reconstitution
 */
@Testcontainers
@DisplayName("JdbcEventStoreRepository Integration Tests")
class JdbcEventStoreRepositoryIntegrationTest {

    @SuppressWarnings("resource") // Lifecycle managed by Testcontainers @Container annotation
    @Container
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16-alpine")
            .withDatabaseName("prometheus_test")
            .withUsername("test")
            .withPassword("test");

    private JdbcEventStoreRepository repository;
    private JdbcTemplate jdbc;

    @BeforeEach
    void setUp() {
        DriverManagerDataSource dataSource = new DriverManagerDataSource();
        dataSource.setDriverClassName("org.postgresql.Driver");
        dataSource.setUrl(postgres.getJdbcUrl());
        dataSource.setUsername(postgres.getUsername());
        dataSource.setPassword(postgres.getPassword());

        jdbc = new JdbcTemplate(dataSource);

        // Create schema
        jdbc.execute("""
                CREATE TABLE IF NOT EXISTS events (
                    id              BIGSERIAL PRIMARY KEY,
                    event_id        UUID NOT NULL UNIQUE,
                    aggregate_id    UUID NOT NULL,
                    aggregate_type  VARCHAR(100) NOT NULL,
                    event_type      VARCHAR(100) NOT NULL,
                    event_data      JSONB NOT NULL,
                    version         INTEGER NOT NULL,
                    occurred_at     TIMESTAMP WITH TIME ZONE NOT NULL,
                    created_at      TIMESTAMP WITH TIME ZONE DEFAULT NOW(),
                    CONSTRAINT uq_aggregate_version UNIQUE (aggregate_id, aggregate_type, version)
                )
                """);

        ObjectMapper objectMapper = new ObjectMapper();
        objectMapper.registerModule(new JavaTimeModule());

        repository = new JdbcEventStoreRepository(jdbc, objectMapper);

        // Clean up between tests
        jdbc.execute("DELETE FROM events");
    }

    @Nested
    @DisplayName("Save Operations")
    class SaveOperations {

        @Test
        @DisplayName("should save account creation event")
        void shouldSaveAccountCreationEvent() {
            // Given
            Account account = Account.create("owner-123", Currency.USD, "SAVINGS");

            // When
            repository.save(account);

            // Then
            assertThat(account.getUncommittedEvents()).isEmpty(); // Cleared after save
            Integer count = jdbc.queryForObject(
                    "SELECT COUNT(*) FROM events WHERE aggregate_type = 'Account'",
                    Integer.class);
            assertThat(count).isEqualTo(1);
        }

        @Test
        @DisplayName("should save multiple events for same account")
        void shouldSaveMultipleEventsForSameAccount() {
            // Given: Create account and perform operations
            Account account = Account.create("owner-123", Currency.USD, "SAVINGS");
            repository.save(account);

            // Load and deposit
            Account loaded = repository.load(account.getId());
            loaded.deposit(Money.of("500.00", Currency.USD), "tx-001", "Salary");
            repository.save(loaded);

            // Load and withdraw
            loaded = repository.load(account.getId());
            loaded.withdraw(Money.of("100.00", Currency.USD), "tx-002", "Coffee");
            repository.save(loaded);

            // Then
            Integer count = jdbc.queryForObject(
                    "SELECT COUNT(*) FROM events WHERE aggregate_id = ?",
                    Integer.class,
                    account.getId().value());
            assertThat(count).isEqualTo(3); // create + deposit + withdraw
        }

        @Test
        @DisplayName("should not save when no uncommitted events")
        void shouldNotSaveWhenNoUncommittedEvents() {
            // Given
            Account account = Account.create("owner-123", Currency.USD, "SAVINGS");
            repository.save(account);

            // Load (no uncommitted events)
            Account loaded = repository.load(account.getId());

            // When
            repository.save(loaded); // Should be a no-op

            // Then
            Integer count = jdbc.queryForObject(
                    "SELECT COUNT(*) FROM events WHERE aggregate_id = ?",
                    Integer.class,
                    account.getId().value());
            assertThat(count).isEqualTo(1); // Only the creation event
        }
    }

    @Nested
    @DisplayName("Load Operations")
    class LoadOperations {

        @Test
        @DisplayName("should load and reconstitute account from events")
        void shouldLoadAndReconstituteAccount() {
            // Given
            Account created = Account.create("owner-123", Currency.EUR, "CHECKING");
            repository.save(created);

            Account withDeposit = repository.load(created.getId());
            withDeposit.deposit(Money.of("1000.00", Currency.EUR), "tx-001", "Salary");
            repository.save(withDeposit);

            Account withWithdrawal = repository.load(created.getId());
            withWithdrawal.withdraw(Money.of("250.00", Currency.EUR), "tx-002", "Rent");
            repository.save(withWithdrawal);

            // When
            Account loaded = repository.load(created.getId());

            // Then
            assertThat(loaded.getId()).isEqualTo(created.getId());
            assertThat(loaded.getOwnerId()).isEqualTo("owner-123");
            assertThat(loaded.getCurrency()).isEqualTo(Currency.EUR);
            assertThat(loaded.getBalance().amount())
                    .isEqualByComparingTo("750.00");
            assertThat(loaded.getVersion()).isEqualTo(3);
            assertThat(loaded.getStatus()).isEqualTo(AccountStatus.ACTIVE);
        }

        @Test
        @DisplayName("should throw when account not found")
        void shouldThrowWhenAccountNotFound() {
            AccountId nonExistent = AccountId.generate();

            assertThatThrownBy(() -> repository.load(nonExistent))
                    .isInstanceOf(AccountNotFoundException.class);
        }
    }

    @Nested
    @DisplayName("Exists Check")
    class ExistsCheck {

        @Test
        @DisplayName("should return true for existing account")
        void shouldReturnTrueForExistingAccount() {
            Account account = Account.create("owner-123", Currency.USD, "SAVINGS");
            repository.save(account);

            assertThat(repository.exists(account.getId())).isTrue();
        }

        @Test
        @DisplayName("should return false for non-existing account")
        void shouldReturnFalseForNonExistingAccount() {
            assertThat(repository.exists(AccountId.generate())).isFalse();
        }
    }

    @Nested
    @DisplayName("Time-Travel Queries")
    class TimeTravelQueries {

        @Test
        @DisplayName("should load events up to specific time")
        void shouldLoadEventsUpToSpecificTime() throws InterruptedException {
            // Given: Create account
            Account account = Account.create("owner-123", Currency.USD, "SAVINGS");
            repository.save(account);

            // Deposit
            Account loaded = repository.load(account.getId());
            loaded.deposit(Money.of("1000.00", Currency.USD), "tx-001", "First");
            repository.save(loaded);

            // Small delay to ensure timestamp difference
            Thread.sleep(50);
            Instant midpoint = Instant.now();
            Thread.sleep(50);

            // Another deposit
            loaded = repository.load(account.getId());
            loaded.deposit(Money.of("500.00", Currency.USD), "tx-002", "Second");
            repository.save(loaded);

            // When: Query at midpoint
            List<DomainEvent> eventsAtMidpoint = repository.loadEventsUntil(
                    account.getId(), midpoint);

            // Then: Should only have create + first deposit
            assertThat(eventsAtMidpoint).hasSize(2);

            Account historicalAccount = Account.reconstitute(eventsAtMidpoint);
            assertThat(historicalAccount.getBalance().amount())
                    .isEqualByComparingTo("1000.00");
        }

        @Test
        @DisplayName("should return empty list for future account query")
        void shouldReturnEmptyForFutureAccountQuery() {
            // Query for an account that doesn't exist yet
            List<DomainEvent> events = repository.loadEventsUntil(
                    AccountId.generate(), Instant.now());

            assertThat(events).isEmpty();
        }
    }

    @Nested
    @DisplayName("Version Management")
    class VersionManagement {

        @Test
        @DisplayName("should return correct version")
        void shouldReturnCorrectVersion() {
            Account account = Account.create("owner-123", Currency.USD, "SAVINGS");
            repository.save(account);

            assertThat(repository.getCurrentVersion(account.getId())).isEqualTo(1);

            Account loaded = repository.load(account.getId());
            loaded.deposit(Money.of("100.00", Currency.USD), "tx-001", "Dep");
            repository.save(loaded);

            assertThat(repository.getCurrentVersion(account.getId())).isEqualTo(2);
        }

        @Test
        @DisplayName("should return 0 for non-existing account version")
        void shouldReturnZeroForNonExisting() {
            assertThat(repository.getCurrentVersion(AccountId.generate())).isEqualTo(0);
        }
    }

    @Nested
    @DisplayName("Optimistic Concurrency")
    class OptimisticConcurrency {

        @Test
        @DisplayName("should detect concurrent modification")
        void shouldDetectConcurrentModification() {
            // Given: Create and save an account
            Account account = Account.create("owner-123", Currency.USD, "SAVINGS");
            repository.save(account);

            // Load two copies (simulating concurrent access)
            Account copy1 = repository.load(account.getId());
            Account copy2 = repository.load(account.getId());

            // Both perform operations
            copy1.deposit(Money.of("100.00", Currency.USD), "tx-001", "First");
            copy2.deposit(Money.of("200.00", Currency.USD), "tx-002", "Second");

            // First save succeeds
            repository.save(copy1);

            // Second save should fail due to version conflict
            assertThatThrownBy(() -> repository.save(copy2))
                    .isInstanceOf(ConcurrentModificationException.class)
                    .hasMessageContaining("modified by another transaction");
        }
    }

    @Nested
    @DisplayName("Full Lifecycle")
    class FullLifecycle {

        @Test
        @DisplayName("should handle complete account lifecycle")
        void shouldHandleCompleteAccountLifecycle() {
            // 1. Create account
            Account account = Account.create("owner-lifecycle", Currency.USD, "SAVINGS");
            repository.save(account);
            AccountId accountId = account.getId();

            // 2. Deposit
            Account loaded = repository.load(accountId);
            loaded.deposit(Money.of("1000.00", Currency.USD), "tx-001", "Initial deposit");
            repository.save(loaded);

            // 3. Multiple withdrawals
            loaded = repository.load(accountId);
            loaded.withdraw(Money.of("200.00", Currency.USD), "tx-002", "Rent");
            repository.save(loaded);

            loaded = repository.load(accountId);
            loaded.withdraw(Money.of("50.00", Currency.USD), "tx-003", "Food");
            repository.save(loaded);

            // 4. Another deposit
            loaded = repository.load(accountId);
            loaded.deposit(Money.of("300.00", Currency.USD), "tx-004", "Bonus");
            repository.save(loaded);

            // 5. Verify final state
            Account finalState = repository.load(accountId);
            assertThat(finalState.getBalance().amount())
                    .isEqualByComparingTo("1050.00"); // 1000 - 200 - 50 + 300
            assertThat(finalState.getVersion()).isEqualTo(5);
            assertThat(finalState.getStatus()).isEqualTo(AccountStatus.ACTIVE);

            // 6. Drain and close
            loaded = repository.load(accountId);
            loaded.withdraw(Money.of("1050.00", Currency.USD), "tx-005", "Drain");
            loaded.close("Account no longer needed");
            repository.save(loaded);

            // 7. Verify closed state
            Account closedState = repository.load(accountId);
            assertThat(closedState.getStatus()).isEqualTo(AccountStatus.CLOSED);
            assertThat(closedState.getBalance().isZero()).isTrue();
            assertThat(closedState.getVersion()).isEqualTo(7);
        }

        @Test
        @DisplayName("should handle multiple independent accounts")
        void shouldHandleMultipleIndependentAccounts() {
            // Create two accounts
            Account account1 = Account.create("owner-1", Currency.USD, "SAVINGS");
            Account account2 = Account.create("owner-2", Currency.EUR, "CHECKING");
            repository.save(account1);
            repository.save(account2);

            // Deposit into both
            Account loaded1 = repository.load(account1.getId());
            loaded1.deposit(Money.of("500.00", Currency.USD), "tx-001", "USD deposit");
            repository.save(loaded1);

            Account loaded2 = repository.load(account2.getId());
            loaded2.deposit(Money.of("300.00", Currency.EUR), "tx-002", "EUR deposit");
            repository.save(loaded2);

            // Verify independence
            Account final1 = repository.load(account1.getId());
            Account final2 = repository.load(account2.getId());

            assertThat(final1.getBalance().amount()).isEqualByComparingTo("500.00");
            assertThat(final1.getCurrency()).isEqualTo(Currency.USD);
            assertThat(final2.getBalance().amount()).isEqualByComparingTo("300.00");
            assertThat(final2.getCurrency()).isEqualTo(Currency.EUR);
        }
    }
}
