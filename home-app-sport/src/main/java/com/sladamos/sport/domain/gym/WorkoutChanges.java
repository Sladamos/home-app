package com.sladamos.sport.domain.gym;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public record WorkoutChanges(
        Optional<LocalDate> day,
        Optional<String> name,
        Optional<Integer> durationSeconds,
        Optional<String> note,
        Optional<List<WorkoutExercise>> exercises) {

    public WorkoutDetails appliedTo(WorkoutDetails details) {
        Optional<Integer> duration = durationSeconds.isPresent() ? durationSeconds : details.durationSeconds();
        return new WorkoutDetails(
                day.orElse(details.day()),
                name.orElse(details.name()),
                duration,
                note.orElse(details.note()),
                exercises.orElse(details.exercises()));
    }
}
