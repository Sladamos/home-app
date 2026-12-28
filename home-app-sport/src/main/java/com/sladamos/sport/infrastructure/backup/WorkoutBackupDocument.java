package com.sladamos.sport.infrastructure.backup;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public record WorkoutBackupDocument(
        UUID id,
        LocalDate day,
        String name,
        Integer durationSeconds,
        String note,
        List<WorkoutExerciseBackupDocument> exercises,
        LocalDate trashedOn) {}
