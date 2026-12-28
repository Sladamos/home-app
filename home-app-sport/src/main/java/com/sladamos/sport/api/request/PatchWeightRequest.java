package com.sladamos.sport.api.request;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDate;

@Schema(name = "PatchSportWeightRequest")
public record PatchWeightRequest(LocalDate day, Integer grams) {}
