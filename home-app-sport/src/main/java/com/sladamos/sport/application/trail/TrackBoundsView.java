package com.sladamos.sport.application.trail;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(
        name = "SportTrackBoundsView",
        requiredProperties = {"south", "west", "north", "east"})
public record TrackBoundsView(double south, double west, double north, double east) {}
