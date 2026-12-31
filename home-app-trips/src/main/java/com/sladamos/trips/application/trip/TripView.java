package com.sladamos.trips.application.trip;

import com.sladamos.trips.application.cost.CostView;
import com.sladamos.trips.application.cost.SettlementView;
import com.sladamos.trips.application.place.PlaceView;
import com.sladamos.trips.application.stay.StayView;
import com.sladamos.trips.domain.trip.TripStatus;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@Schema(
        name = "TripView",
        requiredProperties = {
            "id",
            "place",
            "note",
            "status",
            "version",
            "days",
            "places",
            "stays",
            "costs",
            "settlement"
        })
public record TripView(
        UUID id,
        String place,
        LocalDate startsOn,
        LocalDate endsOn,
        String note,
        TripStatus status,
        int version,
        List<LocalDate> days,
        List<PlaceView> places,
        List<StayView> stays,
        List<CostView> costs,
        SettlementView settlement) {}
