package com.prometheus.account.infrastructure.repository;

import com.prometheus.account.domain.model.AccountId;
import com.prometheus.account.domain.model.AccountPreferences;

import java.util.List;
import java.util.Optional;

/**
 * Repository for account display preferences (nickname, color, is_primary).
 */
public interface AccountPreferencesRepository {

    Optional<AccountPreferences> findByAccountId(AccountId accountId);

    List<AccountPreferences> findByOwnerId(String ownerId);

    void insert(AccountPreferences preferences);

    void update(AccountPreferences preferences);

    /**
     * Set is_primary=true for the given account and false for all other accounts of the same owner.
     */
    void setPrimaryAccount(AccountId accountId, String ownerId);
}
