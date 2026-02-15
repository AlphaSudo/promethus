package com.prometheus.account.infrastructure.repository;

import com.prometheus.account.domain.model.Beneficiary;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Repository for beneficiaries (saved transfer recipients).
 */
public interface BeneficiaryRepository {

    Optional<Beneficiary> findById(UUID id);

    List<Beneficiary> findByOwnerId(String ownerId);

    Beneficiary save(Beneficiary beneficiary);

    void deleteById(UUID id);

    boolean existsByOwnerIdAndTargetAccountId(String ownerId, UUID targetAccountId);
}
