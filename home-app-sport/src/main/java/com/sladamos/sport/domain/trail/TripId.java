package com.sladamos.sport.domain.trail;

import com.sladamos.sport.domain.exception.InvalidSportValueException;
import java.util.UUID;

public record TripId(UUID value) {

    public TripId {
        if (value == null) {
            throw new InvalidSportValueException("sport.validation.id");
        }
    }
}
