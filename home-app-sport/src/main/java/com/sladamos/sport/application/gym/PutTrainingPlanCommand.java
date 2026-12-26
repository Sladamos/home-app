package com.sladamos.sport.application.gym;

import com.sladamos.sport.domain.gym.TrainingPlanDetails;
import com.sladamos.sport.domain.gym.TrainingPlanId;
import java.util.Optional;

public record PutTrainingPlanCommand(TrainingPlanId id, TrainingPlanDetails details, Optional<Boolean> active) {}
