package com.sladamos.sport.infrastructure.backup;

import com.sladamos.sport.domain.swim.SwimStyle;
import java.time.LocalDate;
import java.util.UUID;

public record SwimBackupDocument(
        UUID id,
        LocalDate day,
        String place,
        Integer poolLength,
        int distance,
        int durationSeconds,
        SwimStyle style,
        String note,
        LocalDate trashedOn) {}
