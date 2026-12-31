package com.sladamos.trips.api.request;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDate;

@Schema(
        name = "PutTripRequest",
        requiredProperties = {"place"})
public record PutTripRequest(String place, LocalDate startsOn, LocalDate endsOn, String note) {}
