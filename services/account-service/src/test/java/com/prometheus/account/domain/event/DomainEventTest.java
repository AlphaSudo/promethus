package com.prometheus.account.domain.event;

import com.prometheus.account.domain.model.AccountId;
import com.prometheus.account.domain.model.Currency;
import com.prometheus.account.domain.model.Money;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

import static org.assertj.core.api.Assertions.*;

/**
 * Unit tests for all Domain Events.
 * 
 * Validates event creation, immutability, null constraints,
 * and the sealed interface contract.
 */
class DomainEventTest {

    private final AccountId testAccountId = AccountId.generate();

    @Nested
    @DisplayName("AccountCreatedEvent")
    class AccountCreatedEventTests {

        @Test
        @DisplayName("should create event with all fields populated")
        void shouldCreateEventWithAllFields() {
            AccountCreatedEvent event = AccountCreatedEvent.create(
                    testAccountId, "owner-123", Currency.USD, "SAVINGS");

            assertThat(event.eventId()).isNotNull();
            assertThat(event.occurredAt()).isNotNull();
            assertThat(event.occurredAt()).isBeforeOrEqualTo(Instant.now());
            assertThat(event.version()).isEqualTo(AccountCreatedEvent.CURRENT_VERSION);
            assertThat(event.aggregateId()).isEqualTo(testAccountId.value());
            assertThat(event.ownerId()).isEqualTo("owner-123");
            assertThat(event.currency()).isEqualTo(Currency.USD);
            assertThat(event.accountType()).isEqualTo("SAVINGS");
        }

        @Test
        @DisplayName("should return correct event type name")
        void shouldReturnCorrectEventTypeName() {
            AccountCreatedEvent event = AccountCreatedEvent.create(
                    testAccountId, "owner-123", Currency.USD, "SAVINGS");

            assertThat(event.eventType()).isEqualTo("AccountCreatedEvent");
        }

        @Test
        @DisplayName("should provide convenience accountId method")
        void shouldProvideConvenienceAccountIdMethod() {
            AccountCreatedEvent event = AccountCreatedEvent.create(
                    testAccountId, "owner-123", Currency.EUR, "CHECKING");

            assertThat(event.accountId()).isEqualTo(testAccountId);
        }

        @Test
        @DisplayName("should generate unique event IDs")
        void shouldGenerateUniqueEventIds() {
            AccountCreatedEvent event1 = AccountCreatedEvent.create(
                    testAccountId, "owner-123", Currency.USD, "SAVINGS");
            AccountCreatedEvent event2 = AccountCreatedEvent.create(
                    testAccountId, "owner-123", Currency.USD, "SAVINGS");

            assertThat(event1.eventId()).isNotEqualTo(event2.eventId());
        }

        @Test
        @DisplayName("should reject null eventId in constructor")
        void shouldRejectNullEventId() {
            assertThatThrownBy(() -> new AccountCreatedEvent(
                    null, Instant.now(), 1, UUID.randomUUID(), "owner", Currency.USD, "SAVINGS"))
                    .isInstanceOf(NullPointerException.class);
        }

        @Test
        @DisplayName("should reject null ownerId in constructor")
        void shouldRejectNullOwnerId() {
            assertThatThrownBy(() -> new AccountCreatedEvent(
                    UUID.randomUUID(), Instant.now(), 1, UUID.randomUUID(), null, Currency.USD, "SAVINGS"))
                    .isInstanceOf(NullPointerException.class);
        }

        @Test
        @DisplayName("should reject null currency in constructor")
        void shouldRejectNullCurrency() {
            assertThatThrownBy(() -> new AccountCreatedEvent(
                    UUID.randomUUID(), Instant.now(), 1, UUID.randomUUID(), "owner", null, "SAVINGS"))
                    .isInstanceOf(NullPointerException.class);
        }

        @Test
        @DisplayName("should reject null accountType in constructor")
        void shouldRejectNullAccountType() {
            assertThatThrownBy(() -> new AccountCreatedEvent(
                    UUID.randomUUID(), Instant.now(), 1, UUID.randomUUID(), "owner", Currency.USD, null))
                    .isInstanceOf(NullPointerException.class);
        }
    }

    @Nested
    @DisplayName("MoneyDepositedEvent")
    class MoneyDepositedEventTests {

        @Test
        @DisplayName("should create deposit event with correct fields")
        void shouldCreateDepositEventWithCorrectFields() {
            Money amount = Money.of("500.00", Currency.USD);

            MoneyDepositedEvent event = MoneyDepositedEvent.create(
                    testAccountId, amount, "tx-001", "Salary deposit");

            assertThat(event.eventId()).isNotNull();
            assertThat(event.occurredAt()).isNotNull();
            assertThat(event.aggregateId()).isEqualTo(testAccountId.value());
            assertThat(event.amount()).isEqualByComparingTo(new BigDecimal("500.00"));
            assertThat(event.currencyCode()).isEqualTo("USD");
            assertThat(event.transactionId()).isEqualTo("tx-001");
            assertThat(event.description()).isEqualTo("Salary deposit");
        }

        @Test
        @DisplayName("should return correct event type name")
        void shouldReturnCorrectEventTypeName() {
            MoneyDepositedEvent event = MoneyDepositedEvent.create(
                    testAccountId, Money.of("100.00", Currency.EUR), "tx-001", "Test");

            assertThat(event.eventType()).isEqualTo("MoneyDepositedEvent");
        }

        @Test
        @DisplayName("should allow null description")
        void shouldAllowNullDescription() {
            MoneyDepositedEvent event = MoneyDepositedEvent.create(
                    testAccountId, Money.of("100.00", Currency.USD), "tx-001", null);

            assertThat(event.description()).isNull();
        }

        @Test
        @DisplayName("should reject null transactionId")
        void shouldRejectNullTransactionId() {
            assertThatThrownBy(() -> new MoneyDepositedEvent(
                    UUID.randomUUID(), Instant.now(), 1, UUID.randomUUID(),
                    BigDecimal.TEN, "USD", null, "desc")).isInstanceOf(NullPointerException.class);
        }

        @Test
        @DisplayName("should reject null amount")
        void shouldRejectNullAmount() {
            assertThatThrownBy(() -> new MoneyDepositedEvent(
                    UUID.randomUUID(), Instant.now(), 1, UUID.randomUUID(),
                    null, "USD", "tx-001", "desc")).isInstanceOf(NullPointerException.class);
        }
    }

    @Nested
    @DisplayName("MoneyWithdrawnEvent")
    class MoneyWithdrawnEventTests {

        @Test
        @DisplayName("should create withdrawal event with correct fields")
        void shouldCreateWithdrawalEventWithCorrectFields() {
            Money amount = Money.of("200.00", Currency.GBP);

            MoneyWithdrawnEvent event = MoneyWithdrawnEvent.create(
                    testAccountId, amount, "tx-002", "ATM withdrawal");

            assertThat(event.eventId()).isNotNull();
            assertThat(event.aggregateId()).isEqualTo(testAccountId.value());
            assertThat(event.amount()).isEqualByComparingTo(new BigDecimal("200.00"));
            assertThat(event.currencyCode()).isEqualTo("GBP");
            assertThat(event.transactionId()).isEqualTo("tx-002");
            assertThat(event.description()).isEqualTo("ATM withdrawal");
        }

        @Test
        @DisplayName("should return correct event type name")
        void shouldReturnCorrectEventTypeName() {
            MoneyWithdrawnEvent event = MoneyWithdrawnEvent.create(
                    testAccountId, Money.of("50.00", Currency.EUR), "tx-001", "Test");

            assertThat(event.eventType()).isEqualTo("MoneyWithdrawnEvent");
        }

        @Test
        @DisplayName("should reject null currencyCode")
        void shouldRejectNullCurrencyCode() {
            assertThatThrownBy(() -> new MoneyWithdrawnEvent(
                    UUID.randomUUID(), Instant.now(), 1, UUID.randomUUID(),
                    BigDecimal.TEN, null, "tx-001", "desc")).isInstanceOf(NullPointerException.class);
        }
    }

    @Nested
    @DisplayName("AccountClosedEvent")
    class AccountClosedEventTests {

        @Test
        @DisplayName("should create closed event with correct fields")
        void shouldCreateClosedEventWithCorrectFields() {
            AccountClosedEvent event = AccountClosedEvent.create(
                    testAccountId, "Customer request");

            assertThat(event.eventId()).isNotNull();
            assertThat(event.occurredAt()).isNotNull();
            assertThat(event.aggregateId()).isEqualTo(testAccountId.value());
            assertThat(event.reason()).isEqualTo("Customer request");
            assertThat(event.version()).isEqualTo(AccountClosedEvent.CURRENT_VERSION);
        }

        @Test
        @DisplayName("should return correct event type name")
        void shouldReturnCorrectEventTypeName() {
            AccountClosedEvent event = AccountClosedEvent.create(testAccountId, "Test");

            assertThat(event.eventType()).isEqualTo("AccountClosedEvent");
        }

        @Test
        @DisplayName("should reject null reason")
        void shouldRejectNullReason() {
            assertThatThrownBy(() -> new AccountClosedEvent(
                    UUID.randomUUID(), Instant.now(), 1, UUID.randomUUID(), null))
                    .isInstanceOf(NullPointerException.class);
        }

        @Test
        @DisplayName("should provide convenience accountId method")
        void shouldProvideConvenienceAccountIdMethod() {
            AccountClosedEvent event = AccountClosedEvent.create(testAccountId, "Test");

            assertThat(event.accountId()).isEqualTo(testAccountId);
        }
    }

    @Nested
    @DisplayName("Sealed Interface Contract")
    class SealedInterfaceContract {

        @Test
        @DisplayName("all event types should implement DomainEvent")
        void allEventTypesShouldImplementDomainEvent() {
            DomainEvent created = AccountCreatedEvent.create(
                    testAccountId, "owner", Currency.USD, "SAVINGS");
            DomainEvent deposited = MoneyDepositedEvent.create(
                    testAccountId, Money.of("100.00", Currency.USD), "tx-1", "d");
            DomainEvent withdrawn = MoneyWithdrawnEvent.create(
                    testAccountId, Money.of("50.00", Currency.USD), "tx-2", "w");
            DomainEvent closed = AccountClosedEvent.create(testAccountId, "reason");

            assertThat(created).isInstanceOf(DomainEvent.class);
            assertThat(deposited).isInstanceOf(DomainEvent.class);
            assertThat(withdrawn).isInstanceOf(DomainEvent.class);
            assertThat(closed).isInstanceOf(DomainEvent.class);
        }

        @Test
        @DisplayName("should be exhaustive in pattern matching")
        void shouldBeExhaustiveInPatternMatching() {
            // This test verifies the sealed interface allows exhaustive pattern matching
            DomainEvent event = AccountCreatedEvent.create(
                    testAccountId, "owner", Currency.USD, "SAVINGS");

            String result = switch (event) {
                case AccountCreatedEvent e -> "created";
                case MoneyDepositedEvent e -> "deposited";
                case MoneyWithdrawnEvent e -> "withdrawn";
                case AccountClosedEvent e -> "closed";
            };

            assertThat(result).isEqualTo("created");
        }
    }
}
