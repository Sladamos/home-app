package com.sladamos.sport.application.trail;

import com.sladamos.sport.domain.trail.TrailKind;
import io.swagger.v3.oas.annotations.media.Schema;
import java.util.UUID;

@Schema(
        name = "SportRouteView",
        requiredProperties = {"id", "kind", "name", "region", "estimatedSeconds", "note", "track"})
public record RouteView(
        UUID id, TrailKind kind, String name, String region, Integer estimatedSeconds, String note, TrackView track) {}
