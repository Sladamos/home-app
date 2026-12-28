package com.sladamos.sport.domain.gym;

import com.sladamos.sport.domain.exception.InvalidSportValueException;

public record ExerciseDetails(String name, ExerciseKind kind) {

    public static final int LONGEST_NAME = 100;

    public ExerciseDetails {
        name = name == null ? "" : name.strip();
        if (name.isEmpty() || name.length() > LONGEST_NAME) {
            throw new InvalidSportValueException("sport.validation.exerciseName");
        }
        if (kind == null) {
            throw new InvalidSportValueException("sport.validation.exerciseKind");
        }
    }

    public boolean isNamedLike(ExerciseDetails other) {
        return name.equalsIgnoreCase(other.name());
    }
}
