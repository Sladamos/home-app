package com.sladamos.sport.infrastructure.backup;

import java.util.List;
import java.util.UUID;

public record WorkoutExerciseBackupDocument(UUID exerciseId, List<WorkoutSetBackupDocument> sets) {}
