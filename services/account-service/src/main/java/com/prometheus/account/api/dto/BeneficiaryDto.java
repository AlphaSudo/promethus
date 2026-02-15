package com.prometheus.account.api.dto;

import com.prometheus.account.domain.model.Beneficiary;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.time.Instant;
import java.util.UUID;

/**
 * Request/Response DTOs for Beneficiary API.
 */
public class BeneficiaryDto {

    public record BeneficiaryResponse(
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
        public static BeneficiaryResponse from(Beneficiary b) {
            return new BeneficiaryResponse(
                    b.id(),
                    b.ownerId(),
                    b.name(),
                    b.accountNumber(),
                    b.targetAccountId(),
                    b.beneficiaryGroup(),
                    b.verified(),
                    b.color(),
                    b.imageUrl(),
                    b.createdAt(),
                    b.updatedAt());
        }
    }

    public record CreateBeneficiaryRequest(
            @NotBlank(message = "Name is required") String name,
            @NotNull(message = "Target account ID is required") UUID targetAccountId,
            String accountNumber,
            String beneficiaryGroup
    ) {}

    public record UpdateBeneficiaryRequest(
            String name,
            String accountNumber,
            String beneficiaryGroup,
            String color,
            String imageUrl
    ) {}
}
