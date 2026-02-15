package com.prometheus.account.api.controller;

import com.prometheus.account.api.dto.AccountRequest.*;
import com.prometheus.account.api.dto.AccountResponseDto.*;
import com.prometheus.account.application.service.AccountCommand.*;
import com.prometheus.account.application.service.AccountResponse.*;
import com.prometheus.account.application.service.AccountService;
import com.prometheus.account.domain.model.AccountId;
import com.prometheus.account.domain.model.Currency;
import com.prometheus.account.domain.model.Money;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import com.prometheus.account.infrastructure.security.RateLimit;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;

/**
 * REST Controller for Account operations.
 * 
 * All endpoints require JWT authentication via Casdoor.
 */
@RestController
@RequestMapping("/api/v1/accounts")
@Tag(name = "Accounts", description = "Account management operations")
@SecurityRequirement(name = "oauth2")
public class AccountController {

    private static final Logger log = LoggerFactory.getLogger(AccountController.class);

    private final AccountService accountService;

    public AccountController(AccountService accountService) {
        this.accountService = accountService;
    }

    /**
     * Create a new account.
     */
    @PostMapping
    @Operation(summary = "Create new account", description = "Creates a new bank account")
    @PreAuthorize("hasAnyRole('USER', 'STAFF', 'ADMIN')")
    @RateLimit(maxRequests = 3, windowSeconds = 60)
    public ResponseEntity<AccountCreatedDto> createAccount(
            @Valid @RequestBody CreateAccountRequest request) {

        log.info("Creating account for owner: {}", request.ownerId());

        var command = new CreateAccountCommand(
                request.ownerId(),
                request.currency(),
                request.accountType());

        var response = accountService.createAccount(command);
        var dto = AccountCreatedDto.from(response);

        return ResponseEntity.status(HttpStatus.CREATED).body(dto);
    }

    /**
     * Get account by owner ID (from JWT sub claim).
     * Used for auto-account resolution after login.
     * If no account exists, automatically creates one with default settings.
     */
    @GetMapping("/owner/{ownerId}")
    @Operation(summary = "Get account by owner ID", description = "Finds or creates an account associated with the given owner ID")
    @PreAuthorize("hasAnyRole('USER', 'STAFF', 'ADMIN')")
    public ResponseEntity<AccountDetailsDto> getAccountByOwner(@PathVariable String ownerId) {

        log.info("Looking up account for owner: {}", ownerId);

        var response = accountService.getAccountByOwnerId(ownerId);

        // If no account exists, automatically create one
        if (response == null) {
            log.info("No account found for owner {}, creating new account", ownerId);
            var createCommand = new CreateAccountCommand(
                    ownerId,
                    Currency.USD, // Default currency
                    "CHECKING"); // Default account type
            accountService.createAccount(createCommand);

            // Now fetch the full details
            response = accountService.getAccountByOwnerId(ownerId);
        }

        var dto = AccountDetailsDto.from(response);
        return ResponseEntity.ok(dto);
    }

    /**
     * Get account details.
     */
    @GetMapping("/{accountId}")
    @Operation(summary = "Get account details", description = "Retrieves full account information")
    @PreAuthorize("hasAnyRole('USER', 'STAFF', 'ADMIN')")
    public ResponseEntity<AccountDetailsDto> getAccount(@PathVariable String accountId) {

        log.info("Getting account details: {}", accountId);

        var response = accountService.getAccountDetails(AccountId.from(accountId));
        var dto = AccountDetailsDto.from(response);

        return ResponseEntity.ok(dto);
    }

    /**
     * List all accounts for the given owner (multi-account) with preferences.
     */
    @GetMapping("/owner/{ownerId}/list")
    @Operation(summary = "List accounts by owner", description = "Returns all accounts for the owner with preferences")
    @PreAuthorize("hasAnyRole('USER', 'STAFF', 'ADMIN')")
    public ResponseEntity<java.util.List<AccountSummaryDto>> listAccountsByOwner(@PathVariable String ownerId) {
        log.info("Listing accounts for owner: {}", ownerId);
        var list = accountService.listAccountsByOwner(ownerId);
        var dtos = list.stream().map(AccountSummaryDto::from).toList();
        return ResponseEntity.ok(dtos);
    }

    /**
     * Update account preferences (nickname, color, is_primary).
     */
    @PatchMapping("/{accountId}/preferences")
    @Operation(summary = "Update account preferences", description = "Updates display preferences for an account")
    @PreAuthorize("hasAnyRole('USER', 'STAFF', 'ADMIN')")
    public ResponseEntity<Void> updateAccountPreferences(
            @PathVariable String accountId,
            @RequestBody UpdateAccountPreferencesRequest request) {
        log.info("Updating preferences for account: {}", accountId);
        var details = accountService.getAccountDetails(AccountId.from(accountId));
        var command = new UpdateAccountPreferencesCommand(
                AccountId.from(accountId),
                details.ownerId(),
                request.nickname(),
                request.colorHex(),
                request.isPrimary(),
                request.dailyLimit(),
                request.monthlyLimit());
        accountService.updateAccountPreferences(command);
        return ResponseEntity.noContent().build();
    }

    /**
     * Get account balance.
     */
    @GetMapping("/{accountId}/balance")
    @Operation(summary = "Get account balance", description = "Retrieves current account balance (cached)")
    @PreAuthorize("hasAnyRole('USER', 'STAFF', 'ADMIN')")
    public ResponseEntity<BalanceDto> getBalance(@PathVariable String accountId) {

        log.info("Getting balance for account: {}", accountId);

        var response = accountService.getBalance(AccountId.from(accountId));
        var dto = BalanceDto.from(response);

        return ResponseEntity.ok(dto);
    }

    /**
     * Get balance at specific time (time travel query).
     */
    @GetMapping("/{accountId}/balance/at/{timestamp}")
    @Operation(summary = "Get historical balance", description = "Time travel query: balance at specific point in time")
    @PreAuthorize("hasAnyRole('USER', 'STAFF', 'ADMIN')")
    public ResponseEntity<BalanceDto> getBalanceAtTime(
            @PathVariable String accountId,
            @PathVariable String timestamp) {

        log.info("Getting balance for account {} at time {}", accountId, timestamp);

        Instant asOf = Instant.parse(timestamp);
        var response = accountService.getBalanceAtTime(AccountId.from(accountId), asOf);
        var dto = BalanceDto.from(response);

        return ResponseEntity.ok(dto);
    }

    /**
     * Get paginated transaction history.
     */
    @GetMapping("/{accountId}/transactions")
    @Operation(summary = "Get transaction history", description = "Retrieves paginated transaction history for an account")
    @PreAuthorize("hasAnyRole('USER', 'STAFF', 'ADMIN')")
    public ResponseEntity<TransactionHistoryDto> getTransactionHistory(
            @PathVariable String accountId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {

        log.info("Getting transactions for account {}, page {}, size {}", accountId, page, size);

        var pageable = org.springframework.data.domain.PageRequest.of(page, size);
        var response = accountService.getTransactionHistory(AccountId.from(accountId), pageable);
        var dto = TransactionHistoryDto.from(response);

        return ResponseEntity.ok(dto);
    }

    /**
     * Deposit money into account.
     */
    @PostMapping("/{accountId}/deposit")
    @Operation(summary = "Deposit money", description = "Deposits money into account (idempotent)")
    @PreAuthorize("hasAnyRole('USER', 'STAFF', 'ADMIN')")
    @RateLimit(maxRequests = 10, windowSeconds = 60)
    public ResponseEntity<DepositDto> deposit(
            @PathVariable String accountId,
            @Valid @RequestBody DepositRequest request) {

        log.info("Deposit request: account={}, amount={}, txId={}",
                accountId, request.amount(), request.transactionId());

        var command = new DepositCommand(
                AccountId.from(accountId),
                Money.of(request.amount(), request.currency()),
                request.transactionId(),
                request.description());

        var response = accountService.deposit(command);
        var dto = DepositDto.from(response);

        return ResponseEntity.ok(dto);
    }

    /**
     * Withdraw money from account.
     */
    @PostMapping("/{accountId}/withdraw")
    @Operation(summary = "Withdraw money", description = "Withdraws money from account (idempotent)")
    @PreAuthorize("hasAnyRole('USER', 'STAFF', 'ADMIN')")
    @RateLimit(maxRequests = 10, windowSeconds = 60)
    public ResponseEntity<WithdrawDto> withdraw(
            @PathVariable String accountId,
            @Valid @RequestBody WithdrawRequest request) {

        log.info("Withdraw request: account={}, amount={}, txId={}",
                accountId, request.amount(), request.transactionId());

        var command = new WithdrawCommand(
                AccountId.from(accountId),
                Money.of(request.amount(), request.currency()),
                request.transactionId(),
                request.description());

        var response = accountService.withdraw(command);
        var dto = WithdrawDto.from(response);

        return ResponseEntity.ok(dto);
    }

    /**
     * Transfer money between accounts.
     */
    @PostMapping("/transfer")
    @Operation(summary = "Transfer money", description = "Transfers money between two accounts (idempotent)")
    @PreAuthorize("hasAnyRole('USER', 'STAFF', 'ADMIN')")
    @RateLimit(maxRequests = 5, windowSeconds = 60)
    public ResponseEntity<TransferDto> transfer(@Valid @RequestBody TransferRequest request) {

        log.info("Transfer request: from={}, to={}, amount={}, txId={}",
                request.fromAccountId(), request.toAccountId(),
                request.amount(), request.transactionId());

        var command = new TransferCommand(
                AccountId.from(request.fromAccountId()),
                AccountId.from(request.toAccountId()),
                Money.of(request.amount(), request.currency()),
                request.transactionId(),
                request.description());

        var response = accountService.transfer(command);
        var dto = TransferDto.from(response);

        return ResponseEntity.ok(dto);
    }

    /**
     * Close an account (balance must be zero).
     */
    @PostMapping("/{accountId}/close")
    @Operation(summary = "Close account", description = "Closes an account. Balance must be zero.")
    @PreAuthorize("hasAnyRole('USER', 'STAFF', 'ADMIN')")
    @RateLimit(maxRequests = 3, windowSeconds = 60)
    public ResponseEntity<Void> closeAccount(
            @PathVariable String accountId,
            @Valid @RequestBody CloseAccountRequest request) {

        log.info("Close account request: account={}, reason={}", accountId, request.reason());

        var command = new CloseAccountCommand(
                AccountId.from(accountId),
                request.reason());

        accountService.closeAccount(command);
        return ResponseEntity.noContent().build();
    }
}
