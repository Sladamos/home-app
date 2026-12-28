package com.sladamos.sport.api.request;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDate;
import java.util.UUID;

@Schema(name = "PatchSportTripRequest")
public record PatchTripRequest(String name, LocalDate day, Integer durationSeconds, String note, UUID trackId) {}
