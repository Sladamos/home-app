package com.sladamos.sport.application.health;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDate;
import java.util.UUID;

@Schema(
        name = "SportTrashedWeightView",
        requiredProperties = {"id", "day", "grams", "trashedOn", "purgedOn"})
public record TrashedWeightView(UUID id, LocalDate day, int grams, LocalDate trashedOn, LocalDate purgedOn) {}
