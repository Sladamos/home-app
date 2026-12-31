package com.sladamos.trips.api.request;

import io.swagger.v3.oas.annotations.media.Schema;

/** A time of {@code ""} clears it; a missing one keeps it. */
@Schema(
        name = "PatchTripPlaceRequest",
        requiredProperties = {"version"})
public record PatchPlaceRequest(Integer version, String name, String time, String note, String link) {}
