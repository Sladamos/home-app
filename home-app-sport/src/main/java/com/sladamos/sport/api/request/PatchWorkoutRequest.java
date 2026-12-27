package com.sladamos.sport.api.request;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDate;
import java.util.List;

@Schema(name = "PatchSportWorkoutRequest", description = "A duration of 0 seconds means it was not measured")
public record PatchWorkoutRequest(
        LocalDate day, String name, Integer durationSeconds, String note, List<WorkoutExerciseRequest> exercises) {}
