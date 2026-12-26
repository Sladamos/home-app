package com.sladamos.sport.domain.gym;

import com.sladamos.sport.domain.exception.InvalidSportValueException;
import java.util.List;

public record WorkoutExercise(ExerciseId exercise, List<WorkoutSet> sets) {

    private static final int MOST_SETS = 50;

    public WorkoutExercise {
        sets = sets == null ? List.of() : List.copyOf(sets);
        if (exercise == null) {
            throw new InvalidSportValueException("sport.validation.id");
        }
        if (sets.isEmpty() || sets.size() > MOST_SETS) {
            throw new InvalidSportValueException("sport.validation.workoutSets");
        }
    }
}
