package com.sladamos.organizer.application.warranty;

import com.sladamos.organizer.domain.warranty.ProofContent;
import com.sladamos.organizer.domain.warranty.WarrantyProof;

public record AddProofCommand(WarrantyProof proof, ProofContent content) {}
