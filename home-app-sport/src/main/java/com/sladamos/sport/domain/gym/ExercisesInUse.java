package com.sladamos.sport.domain.gym;

import java.util.Collection;
import java.util.Set;
import java.util.stream.Collectors;

public record ExercisesInUse(Set<ExerciseId> ids) {

    public ExercisesInUse {
        ids = Set.copyOf(ids);
    }

    public boolean allKnownIn(Collection<Exercise> exercises) {
        Set<ExerciseId> known = exercises.stream().map(Exercise::id).collect(Collectors.toSet());
        return known.containsAll(ids);
    }

    public boolean contains(ExerciseId id) {
        return ids.contains(id);
    }
}
