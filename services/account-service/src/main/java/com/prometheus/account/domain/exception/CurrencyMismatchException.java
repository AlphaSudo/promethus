package com.prometheus.account.domain.exception;

/**
 * Exception thrown when operations involve mismatched currencies.
 */
public class CurrencyMismatchException extends DomainException {
    
    public CurrencyMismatchException(String message) {
        super(message);
    }
}
