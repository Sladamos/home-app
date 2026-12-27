package com.sladamos.sport.api.request;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(
        name = "SportWaypointRequest",
        requiredProperties = {"latitude", "longitude"})
public record WaypointRequest(Double latitude, Double longitude, String name) {}
