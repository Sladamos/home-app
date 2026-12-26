package com.sladamos.sport.application.gym;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;
import java.util.UUID;

@Schema(
        name = "SportTrainingPlanView",
        requiredProperties = {"id", "name", "active", "days"})
public record TrainingPlanView(UUID id, String name, boolean active, List<PlanDayView> days) {}
