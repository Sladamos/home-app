package com.sladamos.sport.application.health;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.UUID;

@Schema(
        name = "SportTrashedBloodPressureView",
        requiredProperties = {"id", "measuredAt", "reading", "trashedOn", "purgedOn"})
public record TrashedBloodPressureView(
        UUID id, LocalDateTime measuredAt, BloodPressureReadingView reading, LocalDate trashedOn, LocalDate purgedOn) {}
