package com.sladamos.sport.api.request;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;

@Schema(name = "PutSportTrainingPlanRequest", description = "Without active, the first plan becomes the active one")
public record PutTrainingPlanRequest(String name, List<PlanDayRequest> days, Boolean active) {}
