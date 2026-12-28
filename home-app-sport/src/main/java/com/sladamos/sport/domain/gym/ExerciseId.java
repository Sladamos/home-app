package com.sladamos.sport.domain.gym;

import com.sladamos.sport.domain.exception.InvalidSportValueException;
import java.util.UUID;

public record ExerciseId(UUID value) {

    public ExerciseId {
        if (value == null) {
            throw new InvalidSportValueException("sport.validation.id");
        }
    }
}
