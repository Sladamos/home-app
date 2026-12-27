package com.sladamos.sport.api.request;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;
import java.util.UUID;

@Schema(name = "SportWorkoutExerciseRequest")
public record WorkoutExerciseRequest(UUID exerciseId, List<WorkoutSetRequest> sets) {}
