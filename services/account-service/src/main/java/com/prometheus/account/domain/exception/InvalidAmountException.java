package com.prometheus.account.domain.exception;

/**
 * Exception thrown when an invalid amount is provided.
 */
public class InvalidAmountException extends DomainException {
    
    public InvalidAmountException(String message) {
        super(message);
    }
}
