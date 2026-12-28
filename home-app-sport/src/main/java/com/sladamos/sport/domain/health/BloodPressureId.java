package com.sladamos.sport.domain.health;

import com.sladamos.sport.domain.exception.InvalidSportValueException;
import java.util.UUID;

public record BloodPressureId(UUID value) {

    public BloodPressureId {
        if (value == null) {
            throw new InvalidSportValueException("sport.validation.id");
        }
    }
}
