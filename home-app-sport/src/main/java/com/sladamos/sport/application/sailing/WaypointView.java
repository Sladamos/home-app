package com.sladamos.sport.application.sailing;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(
        name = "SportWaypointView",
        requiredProperties = {"latitude", "longitude", "name"})
public record WaypointView(double latitude, double longitude, String name) {}
