package com.sladamos.sport.application.trail;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(
        name = "SportTrackPointView",
        requiredProperties = {"latitude", "longitude", "elevation"})
public record TrackPointView(double latitude, double longitude, Double elevation) {}
