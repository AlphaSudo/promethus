package com.prometheus.account.application.service;

import com.prometheus.account.domain.model.Beneficiary;
import com.prometheus.account.domain.model.AccountId;
import com.prometheus.account.infrastructure.repository.BeneficiaryRepository;
import com.prometheus.account.infrastructure.repository.EventStoreRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * Application service for beneficiary (saved recipient) operations.
 */
@Service
public class BeneficiaryService {

    private final BeneficiaryRepository beneficiaryRepository;
    private final EventStoreRepository eventStore;

    public BeneficiaryService(BeneficiaryRepository beneficiaryRepository, EventStoreRepository eventStore) {
        this.beneficiaryRepository = beneficiaryRepository;
        this.eventStore = eventStore;
    }

    @Transactional(readOnly = true)
    public List<Beneficiary> listByOwner(String ownerId) {
        return beneficiaryRepository.findByOwnerId(ownerId);
    }

    @Transactional(readOnly = true)
    public Beneficiary getById(UUID id) {
        return beneficiaryRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Beneficiary not found: " + id));
    }

    @Transactional
    public Beneficiary create(String ownerId, String name, UUID targetAccountId, String accountNumber, String group) {
        if (!eventStore.exists(new AccountId(targetAccountId))) {
            throw new IllegalArgumentException("Target account does not exist");
        }
        if (beneficiaryRepository.existsByOwnerIdAndTargetAccountId(ownerId, targetAccountId)) {
            throw new IllegalArgumentException("Beneficiary already exists for this account");
        }
        String g = (group != null && !group.isBlank()) ? group : Beneficiary.GROUP_OTHER;
        Beneficiary b = new Beneficiary(null, ownerId, name, accountNumber, targetAccountId, g, false, null, null, null, null);
        return beneficiaryRepository.save(b);
    }

    @Transactional
    public Beneficiary update(UUID id, String ownerId, String name, String accountNumber, String group, String color, String imageUrl) {
        Beneficiary existing = beneficiaryRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Beneficiary not found: " + id));
        if (!existing.ownerId().equals(ownerId)) {
            throw new IllegalArgumentException("Beneficiary does not belong to owner");
        }
        Beneficiary updated = new Beneficiary(
                existing.id(),
                existing.ownerId(),
                name != null ? name : existing.name(),
                accountNumber != null ? accountNumber : existing.accountNumber(),
                existing.targetAccountId(),
                group != null ? group : existing.beneficiaryGroup(),
                existing.verified(),
                color != null ? color : existing.color(),
                imageUrl != null ? imageUrl : existing.imageUrl(),
                existing.createdAt(),
                Instant.now());
        return beneficiaryRepository.save(updated);
    }

    @Transactional
    public void delete(UUID id, String ownerId) {
        Beneficiary b = beneficiaryRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Beneficiary not found: " + id));
        if (!b.ownerId().equals(ownerId)) {
            throw new IllegalArgumentException("Beneficiary does not belong to owner");
        }
        beneficiaryRepository.deleteById(id);
    }

    @Transactional
    public Beneficiary markVerified(UUID id, String ownerId) {
        Beneficiary b = getById(id);
        if (!b.ownerId().equals(ownerId)) {
            throw new IllegalArgumentException("Beneficiary does not belong to owner");
        }
        Beneficiary verified = new Beneficiary(b.id(), b.ownerId(), b.name(), b.accountNumber(), b.targetAccountId(),
                b.beneficiaryGroup(), true, b.color(), b.imageUrl(), b.createdAt(), Instant.now());
        return beneficiaryRepository.save(verified);
    }
}
