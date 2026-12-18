package com.sladamos.organizer.domain.warranty;

import com.sladamos.organizer.domain.exception.InvalidOrganizerValueException;

public record WarrantyProof(ProofId id, WarrantyId warrantyId, ProofName name, ProofKind kind) {

    public WarrantyProof {
        if (id == null || warrantyId == null || name == null || kind == null) {
            throw new InvalidOrganizerValueException("organizer.validation.proofId");
        }
    }

    public boolean belongsTo(WarrantyId owner) {
        return warrantyId.equals(owner);
    }
}
