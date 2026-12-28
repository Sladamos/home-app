package com.sladamos.sport.application.trail;

import com.sladamos.sport.domain.trail.TrailKind;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDate;
import java.util.UUID;

@Schema(
        name = "SportTrashedTripView",
        requiredProperties = {"id", "kind", "name", "day", "distance", "trashedOn", "purgedOn"})
public record TrashedTripView(
        UUID id, TrailKind kind, String name, LocalDate day, int distance, LocalDate trashedOn, LocalDate purgedOn) {}
