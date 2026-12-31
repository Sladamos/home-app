package com.sladamos.trips.application.person;

import com.sladamos.trips.application.TripsSide;
import io.swagger.v3.oas.annotations.media.Schema;

@Schema(
        name = "TripsSeatView",
        requiredProperties = {"side", "me"})
public record SeatView(TripsSide side, String me, String hostName) {}
