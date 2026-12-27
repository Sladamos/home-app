package com.sladamos.sport.application.trail;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDate;
import java.util.List;

@Schema(
        name = "SportImportedTrackView",
        requiredProperties = {"points", "name", "day", "durationSeconds"})
public record ImportedTrackView(List<TrackPointView> points, String name, LocalDate day, Integer durationSeconds) {}
