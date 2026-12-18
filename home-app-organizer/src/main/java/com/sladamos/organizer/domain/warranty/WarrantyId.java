package com.sladamos.organizer.domain.warranty;

import com.sladamos.organizer.domain.exception.InvalidOrganizerValueException;
import java.util.UUID;

public record WarrantyId(UUID value) {

    public WarrantyId {
        if (value == null) {
            throw new InvalidOrganizerValueException("organizer.validation.warrantyId");
        }
    }
}
