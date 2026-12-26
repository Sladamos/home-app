package com.sladamos.sport.domain.gym;

public record TrainingPlan(TrainingPlanId id, TrainingPlanDetails details, boolean active) {

    public TrainingPlan changed(TrainingPlanDetails newDetails) {
        return new TrainingPlan(id, newDetails, active);
    }

    public TrainingPlan activated(boolean nowActive) {
        return new TrainingPlan(id, details, nowActive);
    }
}
