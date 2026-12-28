package com.sladamos.sport.api.request;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDateTime;

@Schema(name = "PutSportBloodPressureRequest")
public record PutBloodPressureRequest(LocalDateTime measuredAt, BloodPressureReadingRequest reading) {}
