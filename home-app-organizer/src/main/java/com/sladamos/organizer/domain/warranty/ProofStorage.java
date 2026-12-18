package com.sladamos.organizer.domain.warranty;

import java.util.Optional;

public interface ProofStorage {

    void store(WarrantyProof proof, ProofContent content);

    Optional<byte[]> load(WarrantyProof proof);

    void remove(WarrantyProof proof);
}
