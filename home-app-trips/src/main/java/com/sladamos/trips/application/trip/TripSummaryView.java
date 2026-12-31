package com.sladamos.trips.application.trip;

import com.sladamos.trips.domain.trip.TripStatus;
import java.time.LocalDate;
import java.util.UUID;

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
