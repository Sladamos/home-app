package com.sladamos.sport.domain.health;

import com.sladamos.sport.domain.exception.InvalidSportValueException;
import java.util.UUID;

public record WeightId(UUID value) {

    public WeightId {
        if (value == null) {
            throw new InvalidSportValueException("sport.validation.id");
        }
    }
}
