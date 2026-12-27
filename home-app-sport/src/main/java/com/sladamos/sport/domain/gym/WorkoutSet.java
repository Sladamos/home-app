package com.sladamos.sport.domain.gym;

import com.sladamos.sport.domain.exception.InvalidSportValueException;

public record WorkoutSet(int count, int weightGrams) {

    private static final int MOST_COUNT = 3600;
    private static final int HEAVIEST = 1000000;

    public WorkoutSet {
        if (count < 1 || count > MOST_COUNT || weightGrams < 0 || weightGrams > HEAVIEST) {
            throw new InvalidSportValueException("sport.validation.workoutSet");
        }
    }
}
