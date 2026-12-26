package com.sladamos.sport.application.gym;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.UUID;

@Schema(
        name = "SportPlanExerciseView",
        requiredProperties = {"exerciseId", "sets", "countFrom", "countTo", "countStep", "weightStepGrams"})
public record PlanExerciseView(
        UUID exerciseId, int sets, int countFrom, int countTo, int countStep, int weightStepGrams) {}
