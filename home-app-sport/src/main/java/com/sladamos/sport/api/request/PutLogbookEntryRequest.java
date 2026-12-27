package com.sladamos.sport.api.request;

import com.sladamos.sport.domain.sailing.WindDirection;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDateTime;

@Schema(
        name = "PutSportLogbookEntryRequest",
        requiredProperties = {"at", "windForce", "windDirection", "text"})
public record PutLogbookEntryRequest(
        LocalDateTime at, Integer windForce, WindDirection windDirection, Integer course, String text) {}
