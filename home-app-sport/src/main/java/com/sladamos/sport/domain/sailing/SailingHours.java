package com.sladamos.sport.domain.sailing;

import com.sladamos.sport.domain.exception.InvalidSportValueException;
import java.util.Optional;

public record SailingHours(Optional<Integer> total, Optional<Integer> atNight) {

    private static final int MOST_HOURS = 10_000;

    public SailingHours {
        total = total == null ? Optional.empty() : total;
        atNight = atNight == null ? Optional.empty() : atNight;
        if (outOfRange(total) || outOfRange(atNight)) {
            throw new InvalidSportValueException("sport.validation.cruiseHours");
        }
        if (atNight.isPresent() && atNight.get() > total.orElse(0)) {
            throw new InvalidSportValueException("sport.validation.cruiseNightHours");
        }
    }

    private boolean outOfRange(Optional<Integer> hours) {
        return hours.filter(value -> value < 0 || value > MOST_HOURS).isPresent();
    }
}
