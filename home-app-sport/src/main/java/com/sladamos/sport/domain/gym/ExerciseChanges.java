package com.sladamos.sport.domain.gym;

import java.util.Optional;

public record ExerciseChanges(Optional<String> name, Optional<ExerciseKind> kind) {

    public ExerciseDetails appliedTo(ExerciseDetails details) {
        return new ExerciseDetails(name.orElse(details.name()), kind.orElse(details.kind()));
    }
}
