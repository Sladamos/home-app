package com.sladamos.sport.api.request;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(name = "SportWorkoutSetRequest", description = "Count is repetitions, or seconds for a timed exercise")
public record WorkoutSetRequest(Integer count, Integer weightGrams) {}
