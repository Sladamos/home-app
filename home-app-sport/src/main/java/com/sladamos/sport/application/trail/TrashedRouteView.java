package com.sladamos.sport.application.trail;

import com.sladamos.sport.domain.trail.TrailKind;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDate;
import java.util.UUID;

@Schema(
        name = "SportTrashedRouteView",
        requiredProperties = {"id", "kind", "name", "region", "distance", "trashedOn", "purgedOn"})
public record TrashedRouteView(
        UUID id, TrailKind kind, String name, String region, int distance, LocalDate trashedOn, LocalDate purgedOn) {}
