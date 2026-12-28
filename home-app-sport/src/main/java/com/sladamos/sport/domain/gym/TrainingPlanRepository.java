package com.sladamos.sport.domain.gym;

import java.util.List;
import java.util.Optional;

public interface TrainingPlanRepository {

    List<TrainingPlan> all();

    Optional<TrainingPlan> findById(TrainingPlanId id);

    TrainingPlan get(TrainingPlanId id);

    void save(TrainingPlan plan);

    void remove(TrainingPlanId id);
}
