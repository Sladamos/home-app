package com.sladamos.trips.api.request;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.UUID;

@Schema(
        name = "PutTripStayRequest",
        requiredProperties = {"tripId", "name"})
public record PutStayRequest(
        UUID tripId,
        String name,
        LocalDate startsOn,
        LocalDate endsOn,
        LocalTime checkIn,
        Long priceGrosze,
        Boolean booked,
        String address,
        String link,
        String note) {}
