package com.sladamos.sport.application.gym;

import com.sladamos.sport.domain.gym.WorkoutChanges;
import com.sladamos.sport.domain.gym.WorkoutId;

public record ChangeWorkoutCommand(WorkoutId id, WorkoutChanges changes) {}
