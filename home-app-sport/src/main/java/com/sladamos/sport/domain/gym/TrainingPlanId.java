package com.sladamos.sport.domain.gym;

import com.sladamos.sport.domain.exception.InvalidSportValueException;
import java.util.UUID;

public record TrainingPlanId(UUID value) {

    public TrainingPlanId {
        if (value == null) {
            throw new InvalidSportValueException("sport.validation.id");
        }
    }
}
