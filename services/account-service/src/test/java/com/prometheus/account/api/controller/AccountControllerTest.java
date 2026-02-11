package com.prometheus.account.api.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.prometheus.account.api.exception.GlobalExceptionHandler;
import com.prometheus.account.application.service.AccountResponse.*;
import com.prometheus.account.application.service.AccountService;
import com.prometheus.account.domain.exception.*;
import com.prometheus.account.domain.model.*;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Controller tests using MockMvc (no server startup).
 * 
 * Tests the web layer in isolation:
 * - Request/response serialization
 * - Validation rules
 * - HTTP status codes
 * - Error handling (RFC 7807 Problem Details)
 * - Security authorization
 * 
 * IMPORTANT: Path variables like {accountId} must be valid UUIDs
 * because the controller parses them via AccountId.from(String).
 */
@WebMvcTest(AccountController.class)
@Import(GlobalExceptionHandler.class)
@DisplayName("AccountController Tests")
class AccountControllerTest {

        @Autowired
        private MockMvc mockMvc;

        @Autowired
        private ObjectMapper objectMapper;

        @MockBean
        private AccountService accountService;

        // Required to satisfy OAuth2 JWT auto-configuration in test context
        @MockBean
        private JwtDecoder jwtDecoder;

        private static final String BASE_URL = "/api/v1/accounts";

        // Must use valid UUIDs for path variables because controller parses via
        // AccountId.from()
        private static final String ACCOUNT_UUID = UUID.randomUUID().toString();
        private static final String FROM_UUID = UUID.randomUUID().toString();
        private static final String TO_UUID = UUID.randomUUID().toString();

        @Nested
        @DisplayName("Create Account")
        class CreateAccount {

                @Test
                @WithMockUser(roles = "USER")
                @DisplayName("should create account and return 201")
                void shouldCreateAccountAndReturn201() throws Exception {
                        // Given
                        AccountCreatedResponse response = new AccountCreatedResponse(
                                        ACCOUNT_UUID, "owner-123", Currency.USD, "SAVINGS",
                                        Money.zero(Currency.USD), Instant.now());
                        when(accountService.createAccount(any())).thenReturn(response);

                        String requestBody = """
                                        {
                                            "ownerId": "owner-123",
                                            "currency": "USD",
                                            "accountType": "SAVINGS"
                                        }
                                        """;

                        // When/Then
                        mockMvc.perform(post(BASE_URL)
                                        .with(csrf())
                                        .contentType(MediaType.APPLICATION_JSON)
                                        .content(requestBody))
                                        .andExpect(status().isCreated())
                                        .andExpect(jsonPath("$.accountId").value(ACCOUNT_UUID))
                                        .andExpect(jsonPath("$.ownerId").value("owner-123"))
                                        .andExpect(jsonPath("$.currency").value("USD"))
                                        .andExpect(jsonPath("$.accountType").value("SAVINGS"));
                }

                @Test
                @WithMockUser(roles = "USER")
                @DisplayName("should return 400 for missing ownerId")
                void shouldReturn400ForMissingOwnerId() throws Exception {
                        String requestBody = """
                                        {
                                            "currency": "USD",
                                            "accountType": "SAVINGS"
                                        }
                                        """;

                        mockMvc.perform(post(BASE_URL)
                                        .with(csrf())
                                        .contentType(MediaType.APPLICATION_JSON)
                                        .content(requestBody))
                                        .andExpect(status().isBadRequest());
                }

                @Test
                @WithMockUser(roles = "USER")
                @DisplayName("should return 400 for missing currency")
                void shouldReturn400ForMissingCurrency() throws Exception {
                        String requestBody = """
                                        {
                                            "ownerId": "owner-123",
                                            "accountType": "SAVINGS"
                                        }
                                        """;

                        mockMvc.perform(post(BASE_URL)
                                        .with(csrf())
                                        .contentType(MediaType.APPLICATION_JSON)
                                        .content(requestBody))
                                        .andExpect(status().isBadRequest());
                }

                @Test
                @DisplayName("should return 401 for unauthenticated request")
                void shouldReturn401ForUnauthenticated() throws Exception {
                        String requestBody = """
                                        {
                                            "ownerId": "owner-123",
                                            "currency": "USD",
                                            "accountType": "SAVINGS"
                                        }
                                        """;

                        mockMvc.perform(post(BASE_URL)
                                        .with(csrf())
                                        .contentType(MediaType.APPLICATION_JSON)
                                        .content(requestBody))
                                        .andExpect(status().isUnauthorized());
                }
        }

        @Nested
        @DisplayName("Get Account")
        class GetAccount {

                @Test
                @WithMockUser(roles = "USER")
                @DisplayName("should return account details")
                void shouldReturnAccountDetails() throws Exception {
                        // Given
                        AccountDetailsResponse response = new AccountDetailsResponse(
                                        ACCOUNT_UUID, "owner-123", Currency.EUR, "CHECKING",
                                        AccountStatus.ACTIVE, Money.of("500.00", Currency.EUR), 3);
                        when(accountService.getAccountDetails(any())).thenReturn(response);

                        // When/Then
                        mockMvc.perform(get(BASE_URL + "/" + ACCOUNT_UUID))
                                        .andExpect(status().isOk())
                                        .andExpect(jsonPath("$.accountId").value(ACCOUNT_UUID))
                                        .andExpect(jsonPath("$.ownerId").value("owner-123"))
                                        .andExpect(jsonPath("$.status").value("ACTIVE"))
                                        .andExpect(jsonPath("$.version").value(3));
                }

                @Test
                @WithMockUser(roles = "USER")
                @DisplayName("should return 404 for non-existing account")
                void shouldReturn404ForNonExistingAccount() throws Exception {
                        // Given
                        AccountId accountId = AccountId.generate();
                        when(accountService.getAccountDetails(any()))
                                        .thenThrow(new AccountNotFoundException(accountId));

                        // When/Then
                        mockMvc.perform(get(BASE_URL + "/" + accountId))
                                        .andExpect(status().isNotFound())
                                        .andExpect(jsonPath("$.title").value("Account Not Found"));
                }

                @Test
                @WithMockUser(roles = "USER")
                @DisplayName("should return 400 for invalid UUID path variable")
                void shouldReturn400ForInvalidUuid() throws Exception {
                        mockMvc.perform(get(BASE_URL + "/not-a-valid-uuid"))
                                        .andExpect(status().isBadRequest());
                }
        }

        @Nested
        @DisplayName("Get Balance")
        class GetBalance {

                @Test
                @WithMockUser(roles = "USER")
                @DisplayName("should return balance")
                void shouldReturnBalance() throws Exception {
                        // Given
                        BalanceResponse response = new BalanceResponse(
                                        ACCOUNT_UUID, Money.of("750.00", Currency.USD), Instant.now());
                        when(accountService.getBalance(any())).thenReturn(response);

                        // When/Then
                        mockMvc.perform(get(BASE_URL + "/" + ACCOUNT_UUID + "/balance"))
                                        .andExpect(status().isOk())
                                        .andExpect(jsonPath("$.accountId").value(ACCOUNT_UUID))
                                        .andExpect(jsonPath("$.balance").exists());
                }
        }

        @Nested
        @DisplayName("Deposit")
        class Deposit {

                @Test
                @WithMockUser(roles = "USER")
                @DisplayName("should deposit and return 200")
                void shouldDepositAndReturn200() throws Exception {
                        // Given
                        DepositResponse response = new DepositResponse(
                                        ACCOUNT_UUID, "tx-001", Money.of("500.00", Currency.USD),
                                        Money.of("1500.00", Currency.USD), Instant.now());
                        when(accountService.deposit(any())).thenReturn(response);

                        String requestBody = """
                                        {
                                            "accountId": "%s",
                                            "amount": "500.00",
                                            "currency": "USD",
                                            "transactionId": "tx-001",
                                            "description": "Salary"
                                        }
                                        """.formatted(ACCOUNT_UUID);

                        // When/Then
                        mockMvc.perform(post(BASE_URL + "/" + ACCOUNT_UUID + "/deposit")
                                        .with(csrf())
                                        .contentType(MediaType.APPLICATION_JSON)
                                        .content(requestBody))
                                        .andExpect(status().isOk())
                                        .andExpect(jsonPath("$.transactionId").value("tx-001"))
                                        .andExpect(jsonPath("$.accountId").value(ACCOUNT_UUID));
                }

                @Test
                @WithMockUser(roles = "USER")
                @DisplayName("should return 400 for missing amount")
                void shouldReturn400ForMissingAmount() throws Exception {
                        String requestBody = """
                                        {
                                            "accountId": "%s",
                                            "currency": "USD",
                                            "transactionId": "tx-001"
                                        }
                                        """.formatted(ACCOUNT_UUID);

                        mockMvc.perform(post(BASE_URL + "/" + ACCOUNT_UUID + "/deposit")
                                        .with(csrf())
                                        .contentType(MediaType.APPLICATION_JSON)
                                        .content(requestBody))
                                        .andExpect(status().isBadRequest());
                }
        }

        @Nested
        @DisplayName("Withdraw")
        class Withdraw {

                @Test
                @WithMockUser(roles = "USER")
                @DisplayName("should withdraw and return 200")
                void shouldWithdrawAndReturn200() throws Exception {
                        // Given
                        WithdrawResponse response = new WithdrawResponse(
                                        ACCOUNT_UUID, "tx-002", Money.of("200.00", Currency.USD),
                                        Money.of("800.00", Currency.USD), Instant.now());
                        when(accountService.withdraw(any())).thenReturn(response);

                        String requestBody = """
                                        {
                                            "accountId": "%s",
                                            "amount": "200.00",
                                            "currency": "USD",
                                            "transactionId": "tx-002",
                                            "description": "ATM"
                                        }
                                        """.formatted(ACCOUNT_UUID);

                        mockMvc.perform(post(BASE_URL + "/" + ACCOUNT_UUID + "/withdraw")
                                        .with(csrf())
                                        .contentType(MediaType.APPLICATION_JSON)
                                        .content(requestBody))
                                        .andExpect(status().isOk())
                                        .andExpect(jsonPath("$.transactionId").value("tx-002"));
                }

                @Test
                @WithMockUser(roles = "USER")
                @DisplayName("should return 422 for insufficient balance")
                void shouldReturn422ForInsufficientBalance() throws Exception {
                        // Given
                        AccountId accId = AccountId.generate();
                        when(accountService.withdraw(any())).thenThrow(
                                        new InsufficientBalanceException(
                                                        accId,
                                                        Money.of("100.00", Currency.USD),
                                                        Money.of("500.00", Currency.USD)));

                        String requestBody = """
                                        {
                                            "accountId": "%s",
                                            "amount": "500.00",
                                            "currency": "USD",
                                            "transactionId": "tx-003",
                                            "description": "Overdraft"
                                        }
                                        """.formatted(ACCOUNT_UUID);

                        mockMvc.perform(post(BASE_URL + "/" + ACCOUNT_UUID + "/withdraw")
                                        .with(csrf())
                                        .contentType(MediaType.APPLICATION_JSON)
                                        .content(requestBody))
                                        .andExpect(status().isUnprocessableEntity())
                                        .andExpect(jsonPath("$.title").value("Insufficient Balance"));
                }
        }

        @Nested
        @DisplayName("Transfer")
        class Transfer {

                @Test
                @WithMockUser(roles = "USER")
                @DisplayName("should transfer and return 200")
                void shouldTransferAndReturn200() throws Exception {
                        // Given
                        TransferResponse response = new TransferResponse(
                                        "tx-transfer-001",
                                        FROM_UUID, TO_UUID,
                                        Money.of("250.00", Currency.USD),
                                        Money.of("750.00", Currency.USD),
                                        Money.of("450.00", Currency.USD),
                                        Instant.now());
                        when(accountService.transfer(any())).thenReturn(response);

                        String requestBody = """
                                        {
                                            "fromAccountId": "%s",
                                            "toAccountId": "%s",
                                            "amount": "250.00",
                                            "currency": "USD",
                                            "transactionId": "tx-transfer-001",
                                            "description": "Payment"
                                        }
                                        """.formatted(FROM_UUID, TO_UUID);

                        mockMvc.perform(post(BASE_URL + "/transfer")
                                        .with(csrf())
                                        .contentType(MediaType.APPLICATION_JSON)
                                        .content(requestBody))
                                        .andExpect(status().isOk())
                                        .andExpect(jsonPath("$.transactionId").value("tx-transfer-001"))
                                        .andExpect(jsonPath("$.fromAccountId").value(FROM_UUID))
                                        .andExpect(jsonPath("$.toAccountId").value(TO_UUID));
                }

                @Test
                @WithMockUser(roles = "USER")
                @DisplayName("should return 400 for missing transactionId")
                void shouldReturn400ForMissingTransactionId() throws Exception {
                        String requestBody = """
                                        {
                                            "fromAccountId": "%s",
                                            "toAccountId": "%s",
                                            "amount": "250.00",
                                            "currency": "USD"
                                        }
                                        """.formatted(FROM_UUID, TO_UUID);

                        mockMvc.perform(post(BASE_URL + "/transfer")
                                        .with(csrf())
                                        .contentType(MediaType.APPLICATION_JSON)
                                        .content(requestBody))
                                        .andExpect(status().isBadRequest());
                }
        }

        @Nested
        @DisplayName("Error Handling")
        class ErrorHandling {

                @Test
                @WithMockUser(roles = "USER")
                @DisplayName("should return 400 for currency mismatch")
                void shouldReturn400ForCurrencyMismatch() throws Exception {
                        when(accountService.deposit(any())).thenThrow(
                                        new CurrencyMismatchException("Expected USD but got EUR"));

                        String requestBody = """
                                        {
                                            "accountId": "%s",
                                            "amount": "100.00",
                                            "currency": "EUR",
                                            "transactionId": "tx-001"
                                        }
                                        """.formatted(ACCOUNT_UUID);

                        mockMvc.perform(post(BASE_URL + "/" + ACCOUNT_UUID + "/deposit")
                                        .with(csrf())
                                        .contentType(MediaType.APPLICATION_JSON)
                                        .content(requestBody))
                                        .andExpect(status().isBadRequest())
                                        .andExpect(jsonPath("$.title").value("Currency Mismatch"));
                }

                @Test
                @WithMockUser(roles = "USER")
                @DisplayName("should return 409 for account not active")
                void shouldReturn409ForAccountNotActive() throws Exception {
                        AccountId accId = AccountId.generate();
                        when(accountService.deposit(any())).thenThrow(
                                        new AccountNotActiveException(accId));

                        String requestBody = """
                                        {
                                            "accountId": "%s",
                                            "amount": "100.00",
                                            "currency": "USD",
                                            "transactionId": "tx-001"
                                        }
                                        """.formatted(ACCOUNT_UUID);

                        mockMvc.perform(post(BASE_URL + "/" + ACCOUNT_UUID + "/deposit")
                                        .with(csrf())
                                        .contentType(MediaType.APPLICATION_JSON)
                                        .content(requestBody))
                                        .andExpect(status().isConflict())
                                        .andExpect(jsonPath("$.title").value("Account Not Active"));
                }

                @Test
                @WithMockUser(roles = "USER")
                @DisplayName("should return 409 for concurrent modification")
                void shouldReturn409ForConcurrentModification() throws Exception {
                        when(accountService.deposit(any())).thenThrow(
                                        new java.util.ConcurrentModificationException("Version conflict"));

                        String requestBody = """
                                        {
                                            "accountId": "%s",
                                            "amount": "100.00",
                                            "currency": "USD",
                                            "transactionId": "tx-001"
                                        }
                                        """.formatted(ACCOUNT_UUID);

                        mockMvc.perform(post(BASE_URL + "/" + ACCOUNT_UUID + "/deposit")
                                        .with(csrf())
                                        .contentType(MediaType.APPLICATION_JSON)
                                        .content(requestBody))
                                        .andExpect(status().isConflict())
                                        .andExpect(jsonPath("$.title").value("Concurrent Modification"));
                }
        }

        @Nested
        @DisplayName("Security")
        class Security {

                @Test
                @DisplayName("should deny access to unauthenticated GET requests")
                void shouldDenyAccessToUnauthenticatedGet() throws Exception {
                        mockMvc.perform(get(BASE_URL + "/" + ACCOUNT_UUID))
                                        .andExpect(status().isUnauthorized());
                }

                @Test
                @DisplayName("should deny access to unauthenticated POST requests")
                void shouldDenyAccessToUnauthenticatedPost() throws Exception {
                        String requestBody = """
                                        {
                                            "accountId": "%s",
                                            "amount": "100.00",
                                            "currency": "USD",
                                            "transactionId": "tx-001"
                                        }
                                        """.formatted(ACCOUNT_UUID);

                        mockMvc.perform(post(BASE_URL + "/" + ACCOUNT_UUID + "/deposit")
                                        .with(csrf())
                                        .contentType(MediaType.APPLICATION_JSON)
                                        .content(requestBody))
                                        .andExpect(status().isUnauthorized());
                }
        }
}
