package com.sladamos.sport.application.trail;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.UUID;

@Schema(
        name = "SportTrackView",
        requiredProperties = {"id", "distance", "climb", "descent", "highest", "bounds"})
public record TrackView(UUID id, int distance, int climb, int descent, Integer highest, TrackBoundsView bounds) {}
