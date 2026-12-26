package com.sladamos.sport.application.gym;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;
import java.util.UUID;

@Schema(
        name = "SportWorkoutExerciseView",
        requiredProperties = {"exerciseId", "sets"})
public record WorkoutExerciseView(UUID exerciseId, List<WorkoutSetView> sets) {}
