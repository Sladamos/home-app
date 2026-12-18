package com.sladamos.organizer.application.backup;

import com.sladamos.organizer.domain.warranty.ProofContent;
import com.sladamos.organizer.domain.warranty.WarrantyProof;

public record BackedUpProof(WarrantyProof proof, ProofContent content) {}
