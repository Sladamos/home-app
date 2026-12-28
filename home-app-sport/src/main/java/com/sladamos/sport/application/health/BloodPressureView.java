package com.sladamos.sport.application.health;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDateTime;
import java.util.UUID;

@Schema(
        name = "SportBloodPressureView",
        requiredProperties = {"id", "measuredAt", "reading"})
public record BloodPressureView(UUID id, LocalDateTime measuredAt, BloodPressureReadingView reading) {}
