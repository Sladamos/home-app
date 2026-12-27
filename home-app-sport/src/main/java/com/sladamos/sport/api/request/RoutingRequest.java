package com.sladamos.sport.api.request;

import com.sladamos.sport.domain.trail.TrailKind;
import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;

@Schema(
        name = "SportRoutingRequest",
        requiredProperties = {"kind", "waypoints"})
public record RoutingRequest(TrailKind kind, List<TrackPointRequest> waypoints) {}
