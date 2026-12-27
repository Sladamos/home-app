package com.sladamos.sport.infrastructure.backup;

import com.sladamos.sport.domain.trail.TrailKind;
import java.time.LocalDate;
import java.util.UUID;

public record RouteBackupDocument(
        UUID id,
        TrailKind kind,
        String name,
        String region,
        Integer estimatedSeconds,
        String note,
        UUID trackId,
        LocalDate trashedOn) {}
