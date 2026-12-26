package com.sladamos.sport.infrastructure.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;

@Embeddable
public record WorkoutSetJpaValue(
        @Column(name = "exercise_place", nullable = false) int exercisePlace,
        @Column(name = "count_done", nullable = false) int count,
        @Column(name = "weight_grams", nullable = false) int weightGrams) {}
