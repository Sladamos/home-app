package com.sladamos.sport.application.swim;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(
        name = "SportSwimEffortView",
        requiredProperties = {"distance", "durationSeconds"})
public record SwimEffortView(int distance, int durationSeconds) {}
