package com.sladamos.organizer.application.warranty;

import com.sladamos.organizer.domain.warranty.ProofId;
import com.sladamos.organizer.domain.warranty.WarrantyId;

public record ProofKey(WarrantyId warrantyId, ProofId proofId) {}
