package com.sladamos.sport.api.request;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.DayOfWeek;
import java.util.List;

@Schema(name = "SportPlanDayRequest")
public record PlanDayRequest(String name, DayOfWeek weekday, List<PlanExerciseRequest> exercises) {}
