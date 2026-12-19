package com.sladamos.organizer.domain.equipment;

import com.sladamos.organizer.domain.exception.InvalidOrganizerValueException;
import java.time.LocalDate;
import java.util.Optional;

public record EquipmentFacts(
        EquipmentDescription description, Optional<LocalDate> boughtOn, Optional<ManualLink> manualLink) {

    public EquipmentFacts {
        if (description == null || boughtOn == null || manualLink == null) {
            throw new InvalidOrganizerValueException("organizer.validation.request");
        }
    }
}
