package com.sladamos.sport.domain.gym;

import com.sladamos.sport.domain.exception.InvalidSportValueException;

public record PlanExercise(ExerciseId exercise, PlanTarget target) {

    public PlanExercise {
        if (exercise == null || target == null) {
            throw new InvalidSportValueException("sport.validation.planTarget");
        }
    }
}
