package com.sladamos.organizer.domain.contents;

import com.sladamos.organizer.domain.exception.InvalidOrganizerValueException;
import com.sladamos.organizer.domain.warranty.Warranty;
import com.sladamos.organizer.domain.warranty.WarrantyId;
import com.sladamos.organizer.domain.warranty.WarrantyProof;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

public record WarrantyContents(List<Warranty> warranties, List<WarrantyProof> proofs) {

    public WarrantyContents {
        warranties = List.copyOf(warranties);
        proofs = List.copyOf(proofs);
        Set<WarrantyId> warrantyIds = warranties.stream().map(Warranty::id).collect(Collectors.toSet());
        boolean allKnown = proofs.stream().map(WarrantyProof::warrantyId).allMatch(warrantyIds::contains);
        if (!allKnown) {
            throw new InvalidOrganizerValueException("organizer.validation.contents");
        }
    }
}
