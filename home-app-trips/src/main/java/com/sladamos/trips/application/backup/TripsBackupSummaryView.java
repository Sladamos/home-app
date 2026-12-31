package com.sladamos.trips.application.backup;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.Instant;

@Schema(
        name = "TripsBackupSummaryView",
        requiredProperties = {"createdAt", "trips"})
public record TripsBackupSummaryView(Instant createdAt, int trips) {}
