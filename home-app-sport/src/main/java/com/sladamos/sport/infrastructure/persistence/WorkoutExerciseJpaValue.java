package com.sladamos.sport.infrastructure.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import java.util.UUID;

@Embeddable
public record WorkoutExerciseJpaValue(@Column(name = "exercise_id", nullable = false) UUID exerciseId) {}
