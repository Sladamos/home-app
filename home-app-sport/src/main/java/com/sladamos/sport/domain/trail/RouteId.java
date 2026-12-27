package com.sladamos.sport.domain.trail;

import com.sladamos.sport.domain.exception.InvalidSportValueException;
import java.util.UUID;

public record RouteId(UUID value) {

    public RouteId {
        if (value == null) {
            throw new InvalidSportValueException("sport.validation.id");
        }
    }
}
