package com.sladamos.sport.api.request;

import com.sladamos.sport.domain.gym.ExerciseKind;
import io.swagger.v3.oas.annotations.media.Schema;

@Schema(name = "PatchSportExerciseRequest")
public record PatchExerciseRequest(String name, ExerciseKind kind) {}
