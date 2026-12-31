package com.sladamos.trips.api.request;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.UUID;

@Schema(
        name = "PutTripPlaceRequest",
        requiredProperties = {"tripId", "name", "sortKey"})
public record PutPlaceRequest(
        UUID tripId, String name, LocalDate day, LocalTime time, String note, String link, Double sortKey) {}
