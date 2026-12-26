package com.sladamos.sport.application.backup;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.Instant;

@Schema(requiredProperties = {"createdAt", "swims", "weights", "bloodPressures"})
public record SportBackupSummaryView(Instant createdAt, int swims, int weights, int bloodPressures) {}
