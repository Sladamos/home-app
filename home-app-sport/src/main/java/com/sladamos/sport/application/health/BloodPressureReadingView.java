package com.sladamos.sport.application.health;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(
        name = "SportBloodPressureReadingView",
        requiredProperties = {"systolic", "diastolic"})
public record BloodPressureReadingView(int systolic, int diastolic, Integer pulse) {}
