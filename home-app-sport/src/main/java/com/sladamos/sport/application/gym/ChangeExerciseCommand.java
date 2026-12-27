package com.sladamos.sport.application.gym;

import com.sladamos.sport.domain.gym.ExerciseChanges;
import com.sladamos.sport.domain.gym.ExerciseId;

public record ChangeExerciseCommand(ExerciseId id, ExerciseChanges changes) {}
