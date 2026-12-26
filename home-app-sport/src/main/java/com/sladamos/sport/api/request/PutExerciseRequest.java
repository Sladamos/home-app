package com.sladamos.sport.api.request;

import com.sladamos.sport.domain.gym.ExerciseKind;
import io.swagger.v3.oas.annotations.media.Schema;

@Schema(name = "PutSportExerciseRequest")
public record PutExerciseRequest(String name, ExerciseKind kind) {}
