package com.sladamos.trips.api.request;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDate;

@Schema(
        name = "PutTripPlaceSpotRequest",
        requiredProperties = {"version", "sortKey"})
public record PutPlaceSpotRequest(Integer version, LocalDate day, Double sortKey) {}
