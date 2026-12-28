package com.sladamos.sport.api.request;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDateTime;

@Schema(name = "PatchSportBloodPressureRequest")
public record PatchBloodPressureRequest(LocalDateTime measuredAt, BloodPressureReadingRequest reading) {}
