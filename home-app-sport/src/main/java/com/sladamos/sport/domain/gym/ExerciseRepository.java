package com.sladamos.sport.domain.gym;

import java.util.List;
import java.util.Optional;

public interface ExerciseRepository {

    List<Exercise> all();

    Optional<Exercise> findById(ExerciseId id);

    Exercise get(ExerciseId id);

    void save(Exercise exercise);

    void remove(ExerciseId id);
}
