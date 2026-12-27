package com.sladamos.sport.application.sailing;

import com.sladamos.sport.domain.sailing.WindDirection;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDateTime;
import java.util.UUID;

@Schema(
        name = "SportLogbookEntryView",
        requiredProperties = {"id", "at", "windForce", "windDirection", "course", "text"})
public record LogbookEntryView(
        UUID id, LocalDateTime at, int windForce, WindDirection windDirection, Integer course, String text) {}
