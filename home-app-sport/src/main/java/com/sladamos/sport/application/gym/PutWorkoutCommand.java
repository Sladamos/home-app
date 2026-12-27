package com.sladamos.sport.application.gym;

import com.sladamos.sport.domain.gym.WorkoutDetails;
import com.sladamos.sport.domain.gym.WorkoutId;

public record PutWorkoutCommand(WorkoutId id, WorkoutDetails details) {}
