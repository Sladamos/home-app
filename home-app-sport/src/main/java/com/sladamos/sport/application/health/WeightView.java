package com.sladamos.sport.application.health;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDate;
import java.util.UUID;

@Schema(
        name = "SportWeightView",
        requiredProperties = {"id", "day", "grams"})
public record WeightView(UUID id, LocalDate day, int grams) {}
