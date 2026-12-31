package com.sladamos.trips.application.stay;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.UUID;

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
