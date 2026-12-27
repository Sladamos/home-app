package com.sladamos.sport.domain.sailing;

import com.sladamos.sport.domain.exception.InvalidSportValueException;
import java.util.UUID;

public record CruiseId(UUID value) {

    public CruiseId {
        if (value == null) {
            throw new InvalidSportValueException("sport.validation.id");
        }
    }
}
