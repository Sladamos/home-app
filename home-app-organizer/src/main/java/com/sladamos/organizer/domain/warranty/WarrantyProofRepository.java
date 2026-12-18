package com.sladamos.organizer.domain.warranty;

import java.util.List;
import java.util.Optional;

public interface WarrantyProofRepository {

    List<WarrantyProof> all();

    List<WarrantyProof> ofWarranty(WarrantyId warrantyId);

    Optional<WarrantyProof> findById(ProofId id);

    void save(WarrantyProof proof);

    void remove(ProofId id);
}
