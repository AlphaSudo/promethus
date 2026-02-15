package com.prometheus.account.domain.model;

import java.math.BigDecimal;
import java.util.UUID;

/**
 * Read-model for account display preferences (nickname, color, primary flag).
 * Stored in account_preferences table; not part of event-sourced Account aggregate.
 */
public record AccountPreferences(
        UUID accountId,
        String ownerId,
        String nickname,
        String colorHex,
        boolean isPrimary,
        BigDecimal dailyLimit,
        BigDecimal monthlyLimit
) {
    public static AccountPreferences defaultFor(UUID accountId, String ownerId, boolean isPrimary) {
        return new AccountPreferences(accountId, ownerId, null, null, isPrimary, null, null);
    }
}
