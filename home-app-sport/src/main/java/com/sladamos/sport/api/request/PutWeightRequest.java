package com.sladamos.sport.api.request;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDate;

@Schema(name = "PutSportWeightRequest")
public record PutWeightRequest(LocalDate day, Integer grams) {}
