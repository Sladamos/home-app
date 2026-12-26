package com.sladamos.sport.domain.health;

import com.sladamos.sport.domain.exception.InvalidSportValueException;
import java.time.LocalDate;

public record WeightDetails(LocalDate day, Weight weight) {

    public WeightDetails {
        if (day == null) {
            throw new InvalidSportValueException("sport.validation.weightDay");
        }
        if (weight == null) {
            throw new InvalidSportValueException("sport.validation.weight");
        }
    }
}
