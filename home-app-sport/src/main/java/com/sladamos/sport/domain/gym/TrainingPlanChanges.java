package com.sladamos.sport.domain.gym;

import java.util.List;
import java.util.Optional;

public record TrainingPlanChanges(Optional<String> name, Optional<List<PlanDay>> days, Optional<Boolean> active) {

    public TrainingPlanDetails appliedTo(TrainingPlanDetails details) {
        return new TrainingPlanDetails(name.orElse(details.name()), days.orElse(details.days()));
    }
}
