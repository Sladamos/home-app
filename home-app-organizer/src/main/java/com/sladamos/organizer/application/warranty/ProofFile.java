package com.sladamos.organizer.application.warranty;

import com.sladamos.organizer.domain.warranty.WarrantyProof;

public record ProofFile(WarrantyProof proof, byte[] content) {}
