package com.prometheus.account.infrastructure.repository;

import com.prometheus.account.domain.event.DomainEvent;
import com.prometheus.account.domain.model.Account;
import com.prometheus.account.domain.model.AccountId;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

/**
 * Repository interface for Event Store operations.
 * 
 * This is the port (interface) in Hexagonal Architecture.
 * The actual implementation is in infrastructure layer.
 */
public interface EventStoreRepository {

    /**
     * Save an aggregate's uncommitted events to the event store.
     * 
     * @param account The account aggregate with uncommitted events
     * @throws ConcurrentModificationException if optimistic lock fails
     */
    void save(Account account);

    /**
     * Load an account by replaying all its events.
     * 
     * @param accountId The account identifier
     * @return The reconstituted account
     * @throws AccountNotFoundException if no events exist for this account
     */
    Account load(AccountId accountId);

    /**
     * Check if an account exists.
     * 
     * @param accountId The account identifier
     * @return true if events exist for this account
     */
    boolean exists(AccountId accountId);

    /**
     * Load events up to a specific point in time (time travel query).
     * 
     * @param accountId The account identifier
     * @param until     Load events that occurred before this time
     * @return List of events in order
     */
    List<DomainEvent> loadEventsUntil(AccountId accountId, Instant until);

    /**
     * Load all events for an account.
     * 
     * @param accountId The account identifier
     * @return List of all events in version order
     */
    List<DomainEvent> loadAllEvents(AccountId accountId);

    /**
     * Load events for an account with pagination (newest first).
     * 
     * @param accountId The account identifier
     * @param pageable  Pagination parameters
     * @return Page of events in reverse chronological order
     */
    Page<DomainEvent> loadEventsPaginated(AccountId accountId, Pageable pageable);

    /**
     * Get the current version of an aggregate.
     * 
     * @param accountId The account identifier
     * @return Current version number, or 0 if not found
     */
    long getCurrentVersion(AccountId accountId);

    /**
     * Find an account ID by the owner's ID (first account only).
     * 
     * @param ownerId The owner's unique identifier (from JWT sub claim)
     * @return The account ID if found, or null if no account exists for this owner
     */
    String findAccountIdByOwnerId(String ownerId);

    /**
     * Find all account IDs for the given owner (for multi-account listing).
     * 
     * @param ownerId The owner's unique identifier
     * @return List of account IDs in creation order
     */
    List<UUID> findAccountIdsByOwnerId(String ownerId);
}
