package com.sladamos.sport.application.gym;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@Schema(
        name = "SportTrashedWorkoutView",
        requiredProperties = {"id", "day", "name", "exercises", "trashedOn", "purgedOn"})
public record TrashedWorkoutView(
        UUID id,
        LocalDate day,
        String name,
        List<WorkoutExerciseView> exercises,
        LocalDate trashedOn,
        LocalDate purgedOn) {}
