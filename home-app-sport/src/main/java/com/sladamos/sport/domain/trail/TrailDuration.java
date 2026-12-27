package com.sladamos.sport.domain.trail;

import com.sladamos.sport.domain.exception.InvalidSportValueException;
import java.util.Optional;

public record TrailDuration(Optional<Integer> seconds) {

    private static final int LONGEST_SECONDS = 14 * 24 * 3600;

    public TrailDuration {
        seconds = seconds == null ? Optional.empty() : seconds;
        if (seconds.filter(value -> value < 1 || value > LONGEST_SECONDS).isPresent()) {
            throw new InvalidSportValueException("sport.validation.trailDuration");
        }
    }
}
