package com.sladamos.sport.domain.gym;

import java.util.List;
import java.util.Optional;

public interface WorkoutRepository {

    List<Workout> all();

    List<Workout> active();

    List<Workout> trashed();

    Optional<Workout> findById(WorkoutId id);

    Workout get(WorkoutId id);

    void save(Workout workout);

    void remove(WorkoutId id);
}
