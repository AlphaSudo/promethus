package com.prometheus.account.domain.model;

import java.time.Instant;
import java.util.UUID;

/**
 * Saved transfer recipient (contact book entry).
 */
public record Beneficiary(
        UUID id,
        String ownerId,
        String name,
        String accountNumber,
        UUID targetAccountId,
        String beneficiaryGroup,
        boolean verified,
        String color,
        String imageUrl,
        Instant createdAt,
        Instant updatedAt
) {
    public static final String GROUP_FAMILY = "FAMILY";
    public static final String GROUP_FRIENDS = "FRIENDS";
    public static final String GROUP_BUSINESS = "BUSINESS";
    public static final String GROUP_OTHER = "OTHER";
}
