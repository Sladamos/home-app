package com.sladamos.sport.application.backup;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.Instant;

@Schema(
        requiredProperties = {
            "createdAt",
            "swims",
            "weights",
            "bloodPressures",
            "exercises",
            "plans",
            "workouts",
            "routes",
            "trips",
            "cruises"
        })
public record SportBackupSummaryView(
        Instant createdAt,
        int swims,
        int weights,
        int bloodPressures,
        int exercises,
        int plans,
        int workouts,
        int routes,
        int trips,
        int cruises) {}
