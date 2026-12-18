package com.sladamos.organizer.domain.warranty;

import com.sladamos.organizer.domain.exception.InvalidOrganizerValueException;
import java.util.UUID;

public record ProofId(UUID value) {

    public ProofId {
        if (value == null) {
            throw new InvalidOrganizerValueException("organizer.validation.proofId");
        }
    }
}
