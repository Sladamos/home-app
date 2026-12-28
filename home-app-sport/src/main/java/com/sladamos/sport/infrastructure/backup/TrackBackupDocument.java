package com.sladamos.sport.infrastructure.backup;

import java.time.LocalDate;
import java.util.UUID;

public record TrackBackupDocument(
        UUID id,
        LocalDate storedOn,
        int distance,
        int climb,
        int descent,
        Integer highest,
        double south,
        double west,
        double north,
        double east) {}
