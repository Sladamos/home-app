package com.sladamos.trips.application.place;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(
        name = "TripsPlaceMarkView",
        requiredProperties = {"personId", "wants", "been"})
public record PlaceMarkView(String personId, boolean wants, boolean been) {}
