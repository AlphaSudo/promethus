package com.prometheus.account.domain.model;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.prometheus.account.domain.event.*;
import com.prometheus.account.domain.exception.*;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Account Aggregate Root - Event Sourced
 * 
 * The Account is the primary aggregate in the banking domain.
 * It uses Event Sourcing to capture all changes as events.
 * 
 * Key concepts:
 * - State is derived from replaying events
 * - Commands validate and produce events
 * - Events mutate state when applied
 * - Uncommitted events are collected for persistence
 */
public class Account {

    // ═══════════════════════════════════════════════════════════════════════
    // STATE
    // ═══════════════════════════════════════════════════════════════════════

    private AccountId id;
    private String ownerId;
    private Money balance;
    private Currency currency;
    private AccountStatus status;
    private String accountType;
    private long version;

    // Uncommitted events waiting to be persisted
    @JsonIgnore
    private final List<DomainEvent> uncommittedEvents = new ArrayList<>();

    // Private no-arg constructor for factory methods
    private Account() {
    }

    /**
     * Jackson constructor for snapshot deserialization.
     */
    @JsonCreator
    public Account(
            @JsonProperty("id") AccountId id,
            @JsonProperty("ownerId") String ownerId,
            @JsonProperty("balance") Money balance,
            @JsonProperty("currency") Currency currency,
            @JsonProperty("status") AccountStatus status,
            @JsonProperty("accountType") String accountType,
            @JsonProperty("version") long version) {
        this.id = id;
        this.ownerId = ownerId;
        this.balance = balance;
        this.currency = currency;
        this.status = status;
        this.accountType = accountType;
        this.version = version;
    }

    // ═══════════════════════════════════════════════════════════════════════
    // FACTORY METHODS
    // ═══════════════════════════════════════════════════════════════════════

    /**
     * Create a new account.
     * 
     * @param ownerId     The owner's unique identifier
     * @param currency    The account currency
     * @param accountType The type of account (SAVINGS, CHECKING, etc.)
     * @return A new Account with AccountCreatedEvent applied
     */
    public static Account create(String ownerId, Currency currency, String accountType) {
        if (ownerId == null || ownerId.isBlank()) {
            throw new IllegalArgumentException("Owner ID cannot be null or blank");
        }
        if (currency == null) {
            throw new IllegalArgumentException("Currency cannot be null");
        }
        if (accountType == null || accountType.isBlank()) {
            throw new IllegalArgumentException("Account type cannot be null or blank");
        }

        var account = new Account();
        var event = AccountCreatedEvent.create(
                AccountId.generate(),
                ownerId,
                currency,
                accountType);

        account.apply(event);
        return account;
    }

    /**
     * Reconstitute an account from a list of events (Event Sourcing).
     * 
     * @param events The ordered list of events to replay
     * @return The account in its current state
     */
    public static Account reconstitute(List<DomainEvent> events) {
        if (events == null || events.isEmpty()) {
            throw new IllegalArgumentException("Cannot reconstitute from empty events");
        }

        var account = new Account();
        for (DomainEvent event : events) {
            account.applyEvent(event);
        }
        // Clear uncommitted events since these are historical
        account.uncommittedEvents.clear();
        return account;
    }

    // ═══════════════════════════════════════════════════════════════════════
    // COMMANDS (Business Operations)
    // ═══════════════════════════════════════════════════════════════════════

    /**
     * Deposit money into the account.
     * 
     * @param amount        The amount to deposit
     * @param transactionId Unique transaction identifier for idempotency
     * @param description   Transaction description
     */
    public void deposit(Money amount, String transactionId, String description) {
        // Validate business rules
        validateAccountActive();
        validatePositiveAmount(amount);
        validateSameCurrency(amount);

        // Apply the event
        var event = MoneyDepositedEvent.create(
                this.id,
                amount,
                transactionId,
                description);
        apply(event);
    }

    /**
     * Withdraw money from the account.
     * 
     * @param amount        The amount to withdraw
     * @param transactionId Unique transaction identifier for idempotency
     * @param description   Transaction description
     */
    public void withdraw(Money amount, String transactionId, String description) {
        // Validate business rules
        validateAccountActive();
        validatePositiveAmount(amount);
        validateSameCurrency(amount);
        validateSufficientBalance(amount);
        validateSavingsMinBalance(amount);

        // Apply the event
        var event = MoneyWithdrawnEvent.create(
                this.id,
                amount,
                transactionId,
                description);
        apply(event);
    }

    /**
     * Close the account.
     * 
     * @param reason Reason for closing
     */
    public void close(String reason) {
        if (status == AccountStatus.CLOSED) {
            throw new IllegalStateException("Account is already closed");
        }

        if (!balance.isZero()) {
            throw new IllegalStateException(
                    "Cannot close account with non-zero balance: " + balance.toFormattedString());
        }

        var event = AccountClosedEvent.create(this.id, reason);
        apply(event);
    }

    // ═══════════════════════════════════════════════════════════════════════
    // EVENT APPLICATION (State Mutation)
    // ═══════════════════════════════════════════════════════════════════════

    /**
     * Apply an event and track it as uncommitted.
     */
    private void apply(DomainEvent event) {
        applyEvent(event);
        uncommittedEvents.add(event);
    }

    /**
     * Apply an event to mutate state.
     * This is called both when handling new events and when replaying history.
     */
    private void applyEvent(DomainEvent event) {
        switch (event) {
            case AccountCreatedEvent e -> {
                this.id = new AccountId(e.aggregateId());
                this.ownerId = e.ownerId();
                this.currency = e.currency();
                this.balance = Money.zero(e.currency());
                this.status = AccountStatus.ACTIVE;
                this.accountType = e.accountType();
            }
            case MoneyDepositedEvent e -> {
                var depositAmount = Money.of(e.amount(), Currency.valueOf(e.currencyCode()));
                this.balance = this.balance.add(depositAmount);
            }
            case MoneyWithdrawnEvent e -> {
                var withdrawAmount = Money.of(e.amount(), Currency.valueOf(e.currencyCode()));
                this.balance = this.balance.subtract(withdrawAmount);
            }
            case AccountClosedEvent e -> {
                this.status = AccountStatus.CLOSED;
            }
        }
        this.version++;
    }

    // ═══════════════════════════════════════════════════════════════════════
    // INVARIANT VALIDATION
    // ═══════════════════════════════════════════════════════════════════════

    private void validateAccountActive() {
        if (status != AccountStatus.ACTIVE) {
            throw new AccountNotActiveException(id);
        }
    }

    private void validatePositiveAmount(Money amount) {
        if (!amount.isPositive()) {
            throw new InvalidAmountException("Amount must be positive: " + amount);
        }
    }

    private void validateSameCurrency(Money amount) {
        if (!amount.currency().equals(this.currency)) {
            throw new CurrencyMismatchException(
                    String.format("Expected %s but got %s", this.currency, amount.currency()));
        }
    }

    private void validateSufficientBalance(Money amount) {
        if (amount.isGreaterThan(balance)) {
            throw new InsufficientBalanceException(id, balance, amount);
        }
    }

    private void validateSavingsMinBalance(Money amount) {
        if (AccountType.fromString(accountType) == AccountType.SAVINGS) {
            Money resultingBalance = this.balance.subtract(amount);
            Money minBalance = Money.of(AccountType.SAVINGS_MIN_BALANCE, this.currency);
            if (minBalance.isGreaterThan(resultingBalance)) {
                throw new InvalidAmountException(
                        String.format("SAVINGS accounts require a minimum balance of %s. " +
                                "This withdrawal would leave %s", minBalance, resultingBalance));
            }
        }
    }

    // ═══════════════════════════════════════════════════════════════════════
    // GETTERS
    // ═══════════════════════════════════════════════════════════════════════

    public AccountId getId() {
        return id;
    }

    public String getOwnerId() {
        return ownerId;
    }

    public Money getBalance() {
        return balance;
    }

    public Currency getCurrency() {
        return currency;
    }

    public AccountStatus getStatus() {
        return status;
    }

    public String getAccountType() {
        return accountType;
    }

    public long getVersion() {
        return version;
    }

    /**
     * Get uncommitted events (for persistence).
     */
    public List<DomainEvent> getUncommittedEvents() {
        return Collections.unmodifiableList(uncommittedEvents);
    }

    /**
     * Clear uncommitted events after successful persistence.
     */
    public void clearUncommittedEvents() {
        uncommittedEvents.clear();
    }

    /**
     * Replay a historical event (used for post-snapshot event application).
     * Unlike apply(), this does NOT add the event to the uncommitted list.
     */
    public void replayEvent(DomainEvent event) {
        applyEvent(event);
    }
}
