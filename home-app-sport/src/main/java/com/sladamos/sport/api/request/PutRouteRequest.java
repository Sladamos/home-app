package com.sladamos.sport.api.request;

import com.sladamos.sport.domain.trail.TrailKind;
import io.swagger.v3.oas.annotations.media.Schema;
import java.util.UUID;

@Schema(
        name = "PutSportRouteRequest",
        requiredProperties = {"kind", "name", "trackId"})
public record PutRouteRequest(
        TrailKind kind, String name, String region, Integer estimatedSeconds, String note, UUID trackId) {}
