package com.sladamos.sport.application.trail;

import com.sladamos.sport.domain.trail.TrailKind;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDate;
import java.util.UUID;

@Schema(
        name = "SportTripView",
        requiredProperties = {"id", "kind", "name", "day", "durationSeconds", "note", "track", "routeId"})
public record TripView(
        UUID id,
        TrailKind kind,
        String name,
        LocalDate day,
        Integer durationSeconds,
        String note,
        TrackView track,
        UUID routeId) {}
