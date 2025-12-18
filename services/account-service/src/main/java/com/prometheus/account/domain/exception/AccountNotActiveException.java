package com.prometheus.account.domain.exception;

import com.prometheus.account.domain.model.AccountId;

/**
 * Exception thrown when account is not in active state.
 */
public class AccountNotActiveException extends DomainException {
    
    private final AccountId accountId;
    
    public AccountNotActiveException(AccountId accountId) {
        super(String.format("Account %s is not active", accountId));
        this.accountId = accountId;
    }
    
    public AccountId getAccountId() {
        return accountId;
    }
}
