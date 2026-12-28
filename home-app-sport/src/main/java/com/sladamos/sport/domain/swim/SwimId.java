package com.sladamos.sport.domain.swim;

import com.sladamos.sport.domain.exception.InvalidSportValueException;
import java.util.UUID;

public record SwimId(UUID value) {

    public SwimId {
        if (value == null) {
            throw new InvalidSportValueException("sport.validation.id");
        }
    }
}
