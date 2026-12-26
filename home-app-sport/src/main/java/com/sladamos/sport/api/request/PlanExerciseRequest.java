package com.sladamos.sport.api.request;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.UUID;

@Schema(
        name = "SportPlanExerciseRequest",
        description =
                "Counts are repetitions, or seconds for a timed exercise; the steps say how much to add once all sets reach countTo")
public record PlanExerciseRequest(
        UUID exerciseId,
        Integer sets,
        Integer countFrom,
        Integer countTo,
        Integer countStep,
        Integer weightStepGrams) {}
