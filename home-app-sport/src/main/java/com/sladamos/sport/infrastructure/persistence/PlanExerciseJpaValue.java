package com.sladamos.sport.infrastructure.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import java.util.UUID;

@Embeddable
public record PlanExerciseJpaValue(
        @Column(name = "day_place", nullable = false) int dayPlace,
        @Column(name = "exercise_id", nullable = false) UUID exerciseId,
        @Column(name = "sets", nullable = false) int sets,
        @Column(name = "count_from", nullable = false) int countFrom,
        @Column(name = "count_to", nullable = false) int countTo,
        @Column(name = "count_step", nullable = false) int countStep,
        @Column(name = "weight_step_grams", nullable = false) int weightStepGrams) {}
