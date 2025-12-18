package com.prometheus.account.domain.exception;

import com.prometheus.account.domain.model.AccountId;

/**
 * Exception thrown when account is not found.
 */
public class AccountNotFoundException extends DomainException {
    
    private final AccountId accountId;
    
    public AccountNotFoundException(AccountId accountId) {
        super(String.format("Account not found: %s", accountId));
        this.accountId = accountId;
    }
    
    public AccountId getAccountId() {
        return accountId;
    }
}
