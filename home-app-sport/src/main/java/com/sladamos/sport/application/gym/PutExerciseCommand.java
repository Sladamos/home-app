package com.sladamos.sport.application.gym;

import com.sladamos.sport.domain.gym.ExerciseDetails;
import com.sladamos.sport.domain.gym.ExerciseId;

public record PutExerciseCommand(ExerciseId id, ExerciseDetails details) {}
