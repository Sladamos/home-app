package com.sladamos.sport.infrastructure.backup;

import com.sladamos.sport.domain.gym.ExerciseKind;
import java.util.UUID;

public record ExerciseBackupDocument(UUID id, String name, ExerciseKind kind) {}
