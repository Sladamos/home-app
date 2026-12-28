package com.sladamos.sport.application.gym;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@Schema(
        name = "SportWorkoutView",
        requiredProperties = {"id", "day", "name", "note", "exercises"})
public record WorkoutView(
        UUID id,
        LocalDate day,
        String name,
        Integer durationSeconds,
        String note,
        List<WorkoutExerciseView> exercises) {}
