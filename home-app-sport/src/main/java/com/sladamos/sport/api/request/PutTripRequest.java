package com.sladamos.sport.api.request;

import com.sladamos.sport.domain.trail.TrailKind;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDate;
import java.util.UUID;

@Schema(
        name = "PutSportTripRequest",
        requiredProperties = {"kind", "name", "day", "trackId"})
public record PutTripRequest(
        TrailKind kind, String name, LocalDate day, Integer durationSeconds, String note, UUID trackId, UUID routeId) {}
