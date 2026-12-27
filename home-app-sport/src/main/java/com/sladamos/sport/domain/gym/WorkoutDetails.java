package com.sladamos.sport.domain.gym;

import com.sladamos.sport.domain.exception.InvalidSportValueException;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

public record WorkoutDetails(
        LocalDate day, String name, Optional<Integer> durationSeconds, String note, List<WorkoutExercise> exercises) {

    public static final int LONGEST_NAME = 60;
    public static final int LONGEST_NOTE = 1000;
    private static final int LONGEST_DURATION = 86400;
    private static final int MOST_EXERCISES = 30;

    public WorkoutDetails {
        name = name == null ? "" : name.strip();
        note = note == null ? "" : note.strip();
        durationSeconds = durationSeconds == null ? Optional.empty() : durationSeconds.filter(seconds -> seconds != 0);
        exercises = exercises == null ? List.of() : List.copyOf(exercises);
        if (day == null) {
            throw new InvalidSportValueException("sport.validation.workoutDay");
        }
        if (name.isEmpty() || name.length() > LONGEST_NAME) {
            throw new InvalidSportValueException("sport.validation.workoutName");
        }
        if (durationSeconds
                .filter(seconds -> seconds < 1 || seconds > LONGEST_DURATION)
                .isPresent()) {
            throw new InvalidSportValueException("sport.validation.workoutDuration");
        }
        if (note.length() > LONGEST_NOTE) {
            throw new InvalidSportValueException("sport.validation.workoutNote");
        }
        if (exercises.isEmpty() || exercises.size() > MOST_EXERCISES) {
            throw new InvalidSportValueException("sport.validation.workoutExercises");
        }
    }

    public ExercisesInUse exercisesInUse() {
        Set<ExerciseId> ids = exercises.stream().map(WorkoutExercise::exercise).collect(Collectors.toSet());
        return new ExercisesInUse(ids);
    }
}
