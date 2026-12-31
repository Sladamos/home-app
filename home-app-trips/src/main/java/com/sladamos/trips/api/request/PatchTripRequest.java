package com.sladamos.trips.api.request;

import io.swagger.v3.oas.annotations.media.Schema;

/** The dates go together: send both, or leave both out; null dates make the trip an idea. */
@Schema(
        name = "PatchTripRequest",
        requiredProperties = {"version"})
public record PatchTripRequest(Integer version, String place, TripDatesRequest dates, String note) {}
