package com.sladamos.sport.infrastructure.backup;

import com.sladamos.sport.domain.trail.TrailKind;
import java.time.LocalDate;
import java.util.UUID;

public record TripBackupDocument(
        UUID id,
        TrailKind kind,
        String name,
        LocalDate day,
        Integer durationSeconds,
        String note,
        UUID trackId,
        UUID routeId,
        LocalDate trashedOn) {}
