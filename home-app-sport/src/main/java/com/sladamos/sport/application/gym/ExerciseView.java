package com.sladamos.sport.application.gym;

import com.sladamos.sport.domain.gym.ExerciseKind;
import io.swagger.v3.oas.annotations.media.Schema;
import java.util.UUID;

@Schema(
        name = "SportExerciseView",
        requiredProperties = {"id", "name", "kind"})
public record ExerciseView(UUID id, String name, ExerciseKind kind) {}
