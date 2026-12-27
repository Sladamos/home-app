package com.sladamos.sport.domain.gym;

public record Exercise(ExerciseId id, ExerciseDetails details) {

    public boolean takesTheNameOf(Exercise other) {
        return !id.equals(other.id()) && details.isNamedLike(other.details());
    }
}
