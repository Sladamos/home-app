package com.sladamos.trips.application.trip;

import com.sladamos.trips.domain.trip.TripStatus;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDate;
import java.util.UUID;

@Schema(
        name = "TripSummaryView",
        requiredProperties = {"id", "place", "note", "status", "version", "places", "totalGrosze"})
public record TripSummaryView(
        UUID id,
        String place,
        LocalDate startsOn,
        LocalDate endsOn,
        String note,
        TripStatus status,
        int version,
        int places,
        long totalGrosze) {}
