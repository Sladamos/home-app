package com.sladamos.sport.domain.gym;

import com.sladamos.sport.domain.exception.InvalidSportValueException;
import java.util.UUID;

public record WorkoutId(UUID value) {

    public WorkoutId {
        if (value == null) {
            throw new InvalidSportValueException("sport.validation.id");
        }
    }
}
