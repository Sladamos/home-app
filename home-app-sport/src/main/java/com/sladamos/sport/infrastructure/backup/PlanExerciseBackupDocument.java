package com.sladamos.sport.infrastructure.backup;

import java.util.UUID;

public record PlanExerciseBackupDocument(
        UUID exerciseId, int sets, int countFrom, int countTo, int countStep, int weightStepGrams) {}
