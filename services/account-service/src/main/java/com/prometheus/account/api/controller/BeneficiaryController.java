package com.prometheus.account.api.controller;

import com.prometheus.account.api.dto.BeneficiaryDto;
import com.prometheus.account.application.service.BeneficiaryService;
import com.prometheus.account.domain.model.Beneficiary;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

/**
 * REST Controller for Beneficiary (saved recipients) operations.
 */
@RestController
@RequestMapping("/api/v1/owners/{ownerId}/beneficiaries")
@Tag(name = "Beneficiaries", description = "Saved transfer recipients")
@SecurityRequirement(name = "oauth2")
public class BeneficiaryController {

    private static final Logger log = LoggerFactory.getLogger(BeneficiaryController.class);

    private final BeneficiaryService beneficiaryService;

    public BeneficiaryController(BeneficiaryService beneficiaryService) {
        this.beneficiaryService = beneficiaryService;
    }

    @GetMapping
    @Operation(summary = "List beneficiaries", description = "Returns all saved beneficiaries for the owner")
    @PreAuthorize("hasAnyRole('USER', 'STAFF', 'ADMIN')")
    public ResponseEntity<List<BeneficiaryDto.BeneficiaryResponse>> list(@PathVariable String ownerId) {
        log.info("Listing beneficiaries for owner: {}", ownerId);
        var list = beneficiaryService.listByOwner(ownerId);
        var dtos = list.stream().map(BeneficiaryDto.BeneficiaryResponse::from).toList();
        return ResponseEntity.ok(dtos);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get beneficiary", description = "Returns a beneficiary by ID")
    @PreAuthorize("hasAnyRole('USER', 'STAFF', 'ADMIN')")
    public ResponseEntity<BeneficiaryDto.BeneficiaryResponse> get(@PathVariable String ownerId, @PathVariable UUID id) {
        Beneficiary b = beneficiaryService.getById(id);
        if (!b.ownerId().equals(ownerId)) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok(BeneficiaryDto.BeneficiaryResponse.from(b));
    }

    @PostMapping
    @Operation(summary = "Create beneficiary", description = "Adds a new saved recipient")
    @PreAuthorize("hasAnyRole('USER', 'STAFF', 'ADMIN')")
    public ResponseEntity<BeneficiaryDto.BeneficiaryResponse> create(
            @PathVariable String ownerId,
            @Valid @RequestBody BeneficiaryDto.CreateBeneficiaryRequest request) {
        log.info("Creating beneficiary for owner: {}, targetAccount: {}", ownerId, request.targetAccountId());
        Beneficiary b = beneficiaryService.create(
                ownerId,
                request.name(),
                request.targetAccountId(),
                request.accountNumber(),
                request.beneficiaryGroup());
        return ResponseEntity.status(HttpStatus.CREATED).body(BeneficiaryDto.BeneficiaryResponse.from(b));
    }

    @PutMapping("/{id}")
    @Operation(summary = "Update beneficiary", description = "Updates a beneficiary")
    @PreAuthorize("hasAnyRole('USER', 'STAFF', 'ADMIN')")
    public ResponseEntity<BeneficiaryDto.BeneficiaryResponse> update(
            @PathVariable String ownerId,
            @PathVariable UUID id,
            @RequestBody BeneficiaryDto.UpdateBeneficiaryRequest request) {
        Beneficiary b = beneficiaryService.update(
                id, ownerId,
                request.name(),
                request.accountNumber(),
                request.beneficiaryGroup(),
                request.color(),
                request.imageUrl());
        return ResponseEntity.ok(BeneficiaryDto.BeneficiaryResponse.from(b));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Delete beneficiary", description = "Removes a saved recipient")
    @PreAuthorize("hasAnyRole('USER', 'STAFF', 'ADMIN')")
    public ResponseEntity<Void> delete(@PathVariable String ownerId, @PathVariable UUID id) {
        beneficiaryService.delete(id, ownerId);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{id}/verify")
    @Operation(summary = "Mark verified", description = "Marks beneficiary as verified (e.g. after first transfer)")
    @PreAuthorize("hasAnyRole('USER', 'STAFF', 'ADMIN')")
    public ResponseEntity<BeneficiaryDto.BeneficiaryResponse> verify(@PathVariable String ownerId, @PathVariable UUID id) {
        Beneficiary b = beneficiaryService.markVerified(id, ownerId);
        return ResponseEntity.ok(BeneficiaryDto.BeneficiaryResponse.from(b));
    }
}
