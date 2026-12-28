package com.sladamos.sport.application.gym;

import com.sladamos.sport.domain.gym.TrainingPlanChanges;
import com.sladamos.sport.domain.gym.TrainingPlanId;

public record ChangeTrainingPlanCommand(TrainingPlanId id, TrainingPlanChanges changes) {}
