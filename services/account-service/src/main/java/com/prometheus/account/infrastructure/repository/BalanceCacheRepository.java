package com.prometheus.account.infrastructure.repository;

import com.prometheus.account.domain.model.AccountId;
import com.prometheus.account.domain.model.Money;

import java.util.Optional;

/**
 * Repository interface for balance caching.
 * 
 * Provides fast read access to account balances without
 * replaying events from the event store.
 */
public interface BalanceCacheRepository {
    
    /**
     * Cache account balance.
     * 
     * @param accountId The account identifier
     * @param balance The current balance
     */
    void cache(AccountId accountId, Money balance);
    
    /**
     * Get cached balance.
     * 
     * @param accountId The account identifier
     * @return The cached balance, or empty if not cached
     */
    Optional<Money> getBalance(AccountId accountId);
    
    /**
     * Invalidate cached balance.
     * 
     * @param accountId The account identifier
     */
    void invalidate(AccountId accountId);
    
    /**
     * Check if balance is cached.
     * 
     * @param accountId The account identifier
     * @return true if balance is in cache
     */
    boolean isCached(AccountId accountId);
}
