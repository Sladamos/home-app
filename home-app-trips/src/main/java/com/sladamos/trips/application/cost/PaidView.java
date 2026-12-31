package com.sladamos.trips.application.cost;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(
        name = "TripsPaidView",
        requiredProperties = {"personId", "grosze"})
public record PaidView(String personId, long grosze) {}
