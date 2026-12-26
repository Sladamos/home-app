package com.sladamos.sport.domain.swim;

import com.sladamos.sport.domain.exception.InvalidSportValueException;

public record SwimEffort(int distance, int durationSeconds) {

    private static final int LONGEST_DISTANCE = 30_000;

    private static final int LONGEST_DURATION = 86_400;

    public SwimEffort {
        if (distance < 1 || distance > LONGEST_DISTANCE) {
            throw new InvalidSportValueException("sport.validation.swimDistance");
        }
        if (durationSeconds < 1 || durationSeconds > LONGEST_DURATION) {
            throw new InvalidSportValueException("sport.validation.swimDuration");
        }
    }
}
