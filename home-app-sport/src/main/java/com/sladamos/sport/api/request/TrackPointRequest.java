package com.sladamos.sport.api.request;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(
        name = "SportTrackPointRequest",
        requiredProperties = {"latitude", "longitude"})
public record TrackPointRequest(Double latitude, Double longitude, Double elevation) {}
