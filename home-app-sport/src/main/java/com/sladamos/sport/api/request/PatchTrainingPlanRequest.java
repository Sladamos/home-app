package com.sladamos.sport.api.request;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;

@Schema(name = "PatchSportTrainingPlanRequest", description = "An active plan makes the other plans inactive")
public record PatchTrainingPlanRequest(String name, List<PlanDayRequest> days, Boolean active) {}
