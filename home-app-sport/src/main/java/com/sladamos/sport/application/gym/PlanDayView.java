package com.sladamos.sport.application.gym;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.DayOfWeek;
import java.util.List;

@Schema(
        name = "SportPlanDayView",
        requiredProperties = {"name", "weekday", "exercises"})
public record PlanDayView(String name, DayOfWeek weekday, List<PlanExerciseView> exercises) {}
