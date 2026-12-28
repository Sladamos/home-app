package com.sladamos.sport.application.gym;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(
        name = "SportWorkoutSetView",
        requiredProperties = {"count", "weightGrams"})
public record WorkoutSetView(int count, int weightGrams) {}
