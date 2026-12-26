package com.sladamos.sport.domain.health;

import java.time.LocalDate;
import java.util.Optional;

public record WeightChanges(Optional<LocalDate> day, Optional<Weight> weight) {

    public WeightDetails appliedTo(WeightDetails details) {
        return new WeightDetails(day.orElse(details.day()), weight.orElse(details.weight()));
    }
}
