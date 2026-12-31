package com.sladamos.trips.application.stay;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.UUID;

@Schema(
        name = "TripsStayView",
        requiredProperties = {"id", "name", "booked", "address", "link", "note", "version"})
public record StayView(
        UUID id,
        String name,
        LocalDate startsOn,
        LocalDate endsOn,
        LocalTime checkIn,
        Long priceGrosze,
        boolean booked,
        String address,
        String link,
        String note,
        int version) {}
