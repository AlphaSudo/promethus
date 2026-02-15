package com.prometheus.account.application.service;

import com.prometheus.account.application.service.AccountCommand.*;
import com.prometheus.account.application.service.AccountResponse.*;
import com.prometheus.account.domain.model.Account;
import com.prometheus.account.domain.model.AccountId;
import com.prometheus.account.domain.model.AccountPreferences;
import com.prometheus.account.domain.model.Money;
import com.prometheus.account.infrastructure.repository.AccountPreferencesRepository;
import com.prometheus.account.infrastructure.repository.BalanceCacheRepository;
import com.prometheus.account.infrastructure.repository.EventStoreRepository;
import com.prometheus.account.infrastructure.service.IdempotencyService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

/**
 * Account Application Service - Orchestrates use cases.
 * 
 * This is the application layer that:
 * - Receives commands from controllers
 * - Loads aggregates from repositories
 * - Invokes domain logic
 * - Persists changes
 * - Updates caches
 * - Returns responses
 * 
 * Uses Virtual Threads (Java 21) for efficient I/O handling.
 */
@Service
public class AccountService {

        private static final Logger log = LoggerFactory.getLogger(AccountService.class);

        private final EventStoreRepository eventStore;
        private final BalanceCacheRepository balanceCache;
        private final IdempotencyService idempotency;
        private final AccountPreferencesRepository accountPreferencesRepository;

        public AccountService(
                        EventStoreRepository eventStore,
                        BalanceCacheRepository balanceCache,
                        IdempotencyService idempotency,
                        AccountPreferencesRepository accountPreferencesRepository) {
                this.eventStore = eventStore;
                this.balanceCache = balanceCache;
                this.idempotency = idempotency;
                this.accountPreferencesRepository = accountPreferencesRepository;
        }

        // ═══════════════════════════════════════════════════════════════════════
        // COMMANDS (Write Operations)
        // ═══════════════════════════════════════════════════════════════════════

        /**
         * Create a new account.
         */
        @Transactional
        public AccountCreatedResponse createAccount(CreateAccountCommand command) {
                log.info("Creating account for owner: {}, currency: {}, type: {}",
                                command.ownerId(), command.currency(), command.accountType());

                // Create the aggregate
                Account account = Account.create(
                                command.ownerId(),
                                command.currency(),
                                command.accountType());

                // Save to event store
                eventStore.save(account);

                // Cache the initial balance
                balanceCache.cache(account.getId(), account.getBalance());

                // Create account preferences (first account per owner is primary)
                var accountIds = eventStore.findAccountIdsByOwnerId(command.ownerId());
                boolean isPrimary = accountIds.size() == 1;
                accountPreferencesRepository.insert(
                        AccountPreferences.defaultFor(account.getId().value(), command.ownerId(), isPrimary));

                log.info("Created account: {}", account.getId());

                return new AccountCreatedResponse(
                                account.getId().toString(),
                                account.getOwnerId(),
                                account.getCurrency(),
                                account.getAccountType(),
                                account.getBalance(),
                                Instant.now());
        }

        /**
         * Deposit money into an account (with idempotency).
         */
        @Transactional
        public DepositResponse deposit(DepositCommand command) {
                log.info("Deposit request: accountId={}, amount={}, transactionId={}",
                                command.accountId(), command.amount().toFormattedString(), command.transactionId());

                return idempotency.executeOnce(command.transactionId(), () -> {
                        // Load account from event store
                        Account account = eventStore.load(command.accountId());

                        // Execute domain operation
                        account.deposit(
                                        command.amount(),
                                        command.transactionId(),
                                        command.description());

                        // Save new events
                        eventStore.save(account);

                        // Update cache
                        balanceCache.cache(account.getId(), account.getBalance());

                        log.info("Deposit completed: accountId={}, newBalance={}",
                                        account.getId(), account.getBalance().toFormattedString());

                        return new DepositResponse(
                                        command.accountId().toString(),
                                        command.transactionId(),
                                        command.amount(),
                                        account.getBalance(),
                                        Instant.now());
                });
        }

        /**
         * Withdraw money from an account (with idempotency).
         */
        @Transactional
        public WithdrawResponse withdraw(WithdrawCommand command) {
                log.info("Withdraw request: accountId={}, amount={}, transactionId={}",
                                command.accountId(), command.amount().toFormattedString(), command.transactionId());

                return idempotency.executeOnce(command.transactionId(), () -> {
                        // Load account from event store
                        Account account = eventStore.load(command.accountId());

                        // Execute domain operation (validates sufficient balance)
                        account.withdraw(
                                        command.amount(),
                                        command.transactionId(),
                                        command.description());

                        // Save new events
                        eventStore.save(account);

                        // Update cache
                        balanceCache.cache(account.getId(), account.getBalance());

                        log.info("Withdrawal completed: accountId={}, newBalance={}",
                                        account.getId(), account.getBalance().toFormattedString());

                        return new WithdrawResponse(
                                        command.accountId().toString(),
                                        command.transactionId(),
                                        command.amount(),
                                        account.getBalance(),
                                        Instant.now());
                });
        }

        /**
         * Transfer money between accounts (with idempotency).
         */
        @Transactional
        public TransferResponse transfer(TransferCommand command) {
                log.info("Transfer request: from={}, to={}, amount={}, transactionId={}",
                                command.fromAccountId(), command.toAccountId(),
                                command.amount().toFormattedString(), command.transactionId());

                return idempotency.executeOnce(command.transactionId(), () -> {
                        // Load both accounts
                        Account fromAccount = eventStore.load(command.fromAccountId());
                        Account toAccount = eventStore.load(command.toAccountId());

                        // ── Currency mismatch prevention ─────────────────────────
                        if (!fromAccount.getCurrency().equals(toAccount.getCurrency())) {
                                throw new com.prometheus.account.domain.exception.CurrencyMismatchException(
                                                String.format("Cannot transfer between different currencies: source=%s, destination=%s",
                                                                fromAccount.getCurrency(), toAccount.getCurrency()));
                        }

                        // Withdraw from source (validates balance)
                        fromAccount.withdraw(
                                        command.amount(),
                                        command.transactionId() + "-out",
                                        "Transfer to " + command.toAccountId());

                        // Deposit to destination
                        toAccount.deposit(
                                        command.amount(),
                                        command.transactionId() + "-in",
                                        "Transfer from " + command.fromAccountId());

                        // Save both
                        eventStore.save(fromAccount);
                        eventStore.save(toAccount);

                        // Update caches
                        balanceCache.cache(fromAccount.getId(), fromAccount.getBalance());
                        balanceCache.cache(toAccount.getId(), toAccount.getBalance());

                        log.info("Transfer completed: from={} ({}) to={} ({})",
                                        fromAccount.getId(), fromAccount.getBalance().toFormattedString(),
                                        toAccount.getId(), toAccount.getBalance().toFormattedString());

                        return new TransferResponse(
                                        command.transactionId(),
                                        command.fromAccountId().toString(),
                                        command.toAccountId().toString(),
                                        command.amount(),
                                        fromAccount.getBalance(),
                                        toAccount.getBalance(),
                                        Instant.now());
                });
        }

        // ═══════════════════════════════════════════════════════════════════════
        // QUERIES (Read Operations)
        // ═══════════════════════════════════════════════════════════════════════

        /**
         * Close an account (balance must be zero).
         */
        @Transactional
        public void closeAccount(CloseAccountCommand command) {
                log.info("Close account request: accountId={}, reason={}", command.accountId(), command.reason());

                Account account = eventStore.load(command.accountId());
                account.close(command.reason());
                eventStore.save(account);
                balanceCache.invalidate(command.accountId());

                log.info("Account closed: {}", command.accountId());
        }

        /**
         * Get current account balance (cache-first).
         */
        @Transactional(readOnly = true)
        public BalanceResponse getBalance(AccountId accountId) {
                // Try cache first (fast path)
                Money balance = balanceCache.getBalance(accountId)
                                .orElseGet(() -> {
                                        // Cache miss - load from event store
                                        Account account = eventStore.load(accountId);
                                        balanceCache.cache(accountId, account.getBalance());
                                        return account.getBalance();
                                });

                return new BalanceResponse(
                                accountId.toString(),
                                balance,
                                Instant.now());
        }

        /**
         * Get balance at a specific point in time (time travel query).
         */
        @Transactional(readOnly = true)
        public BalanceResponse getBalanceAtTime(AccountId accountId, Instant asOf) {
                var events = eventStore.loadEventsUntil(accountId, asOf);

                if (events.isEmpty()) {
                        throw new com.prometheus.account.domain.exception.AccountNotFoundException(accountId);
                }

                Account account = Account.reconstitute(events);

                return new BalanceResponse(
                                accountId.toString(),
                                account.getBalance(),
                                asOf);
        }

        /**
         * Get full account details.
         */
        @Transactional(readOnly = true)
        public AccountDetailsResponse getAccountDetails(AccountId accountId) {
                Account account = eventStore.load(accountId);

                return new AccountDetailsResponse(
                                account.getId().toString(),
                                account.getOwnerId(),
                                account.getCurrency(),
                                account.getAccountType(),
                                account.getStatus(),
                                account.getBalance(),
                                account.getVersion());
        }

        /**
         * Check if an account exists.
         */
        @Transactional(readOnly = true)
        public boolean accountExists(AccountId accountId) {
                return eventStore.exists(accountId);
        }

        /**
         * Find an account by owner ID (from JWT sub claim).
         * Returns the first account for the owner (e.g. for backward compatibility).
         * 
         * @return Account details if found, null if no account exists for this owner
         */
        @Transactional(readOnly = true)
        public AccountDetailsResponse getAccountByOwnerId(String ownerId) {
                String accountIdStr = eventStore.findAccountIdByOwnerId(ownerId);
                if (accountIdStr == null) {
                        return null;
                }
                return getAccountDetails(AccountId.from(accountIdStr));
        }

        /**
         * List all accounts for the given owner with preferences (for multi-account UI).
         */
        @Transactional(readOnly = true)
        public java.util.List<AccountResponse.AccountSummaryResponse> listAccountsByOwner(String ownerId) {
                var prefsList = accountPreferencesRepository.findByOwnerId(ownerId);
                if (prefsList.isEmpty()) {
                        return java.util.List.of();
                }
                var result = new java.util.ArrayList<AccountResponse.AccountSummaryResponse>();
                for (AccountPreferences prefs : prefsList) {
                        AccountId aid = new AccountId(prefs.accountId());
                        if (!eventStore.exists(aid)) {
                                continue;
                        }
                        AccountDetailsResponse details = getAccountDetails(aid);
                        result.add(new AccountResponse.AccountSummaryResponse(
                                details.accountId(),
                                details.ownerId(),
                                details.currency(),
                                details.accountType(),
                                details.status(),
                                details.balance(),
                                details.version(),
                                prefs.nickname(),
                                prefs.colorHex(),
                                prefs.isPrimary()));
                }
                return result;
        }

        /**
         * Update account display preferences (nickname, color, is_primary).
         */
        @Transactional
        public void updateAccountPreferences(AccountCommand.UpdateAccountPreferencesCommand command) {
                AccountPreferences current = accountPreferencesRepository.findByAccountId(command.accountId())
                                .orElseThrow(() -> new com.prometheus.account.domain.exception.AccountNotFoundException(command.accountId()));
                String nickname = command.nickname() != null ? command.nickname() : current.nickname();
                String colorHex = command.colorHex() != null ? command.colorHex() : current.colorHex();
                boolean isPrimary = command.isPrimary() != null ? command.isPrimary() : current.isPrimary();
                java.math.BigDecimal dailyLimit = command.dailyLimit() != null ? command.dailyLimit() : current.dailyLimit();
                java.math.BigDecimal monthlyLimit = command.monthlyLimit() != null ? command.monthlyLimit() : current.monthlyLimit();
                AccountPreferences updated = new AccountPreferences(
                        command.accountId().value(),
                        command.ownerId(),
                        nickname,
                        colorHex,
                        isPrimary,
                        dailyLimit,
                        monthlyLimit);
                accountPreferencesRepository.update(updated);
                if (isPrimary) {
                        accountPreferencesRepository.setPrimaryAccount(command.accountId(), command.ownerId());
                }
        }

        /**
         * Get paginated transaction history.
         */
        @Transactional(readOnly = true)
        public TransactionHistoryResponse getTransactionHistory(AccountId accountId,
                        org.springframework.data.domain.Pageable pageable) {
                if (!eventStore.exists(accountId)) {
                        throw new com.prometheus.account.domain.exception.AccountNotFoundException(accountId);
                }

                var eventsPage = eventStore.loadEventsPaginated(accountId, pageable);

                var transactions = eventsPage.stream()
                                .map(this::mapEventToTransaction)
                                .toList();

                return new TransactionHistoryResponse(
                                accountId.toString(),
                                transactions,
                                eventsPage.getNumber(),
                                eventsPage.getSize(),
                                eventsPage.getTotalElements(),
                                eventsPage.getTotalPages());
        }

        private TransactionEntryResponse mapEventToTransaction(com.prometheus.account.domain.event.DomainEvent event) {
                // Map different event types to transaction entries
                if (event instanceof com.prometheus.account.domain.event.MoneyDepositedEvent e) {
                        return new TransactionEntryResponse(
                                        e.eventId().toString(),
                                        "DEPOSIT",
                                        e.amount(),
                                        e.currencyCode(),
                                        e.transactionId(),
                                        e.description(),
                                        e.occurredAt());
                } else if (event instanceof com.prometheus.account.domain.event.MoneyWithdrawnEvent e) {
                        return new TransactionEntryResponse(
                                        e.eventId().toString(),
                                        "WITHDRAWAL",
                                        e.amount().negate(), // Withdrawals are negative in history
                                        e.currencyCode(),
                                        e.transactionId(),
                                        e.description(),
                                        e.occurredAt());
                } else if (event instanceof com.prometheus.account.domain.event.AccountCreatedEvent e) {
                        return new TransactionEntryResponse(
                                        e.eventId().toString(),
                                        "ACCOUNT_CREATED",
                                        java.math.BigDecimal.ZERO,
                                        e.currency().name(),
                                        "init",
                                        "Account Created",
                                        e.occurredAt());
                } else if (event instanceof com.prometheus.account.domain.event.AccountClosedEvent e) {
                        return new TransactionEntryResponse(
                                        e.eventId().toString(),
                                        "ACCOUNT_CLOSED",
                                        java.math.BigDecimal.ZERO,
                                        "UNK", // Currency not in close event
                                        "close",
                                        "Account Closed: " + e.reason(),
                                        e.occurredAt());
                } else {
                        // Fallback for unknown events
                        return new TransactionEntryResponse(
                                        event.eventId().toString(),
                                        event.eventType(),
                                        java.math.BigDecimal.ZERO,
                                        "UNK",
                                        "-",
                                        "Unknown Event",
                                        event.occurredAt());
                }
        }
}
