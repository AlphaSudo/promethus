package com.prometheus.account.domain.exception;

import com.prometheus.account.domain.model.AccountId;
import com.prometheus.account.domain.model.Money;

/**
 * Exception thrown when withdrawal exceeds available balance.
 */
public class InsufficientBalanceException extends DomainException {
    
    private final AccountId accountId;
    private final Money currentBalance;
    private final Money requestedAmount;
    
    public InsufficientBalanceException(AccountId accountId, Money currentBalance, Money requestedAmount) {
        super(String.format(
            "Insufficient balance in account %s. Current: %s, Requested: %s",
            accountId, currentBalance.toFormattedString(), requestedAmount.toFormattedString()
        ));
        this.accountId = accountId;
        this.currentBalance = currentBalance;
        this.requestedAmount = requestedAmount;
    }
    
    public AccountId getAccountId() {
        return accountId;
    }
    
    public Money getCurrentBalance() {
        return currentBalance;
    }
    
    public Money getRequestedAmount() {
        return requestedAmount;
    }
}
