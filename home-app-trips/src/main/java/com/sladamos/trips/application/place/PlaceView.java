package com.sladamos.trips.application.place;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.UUID;

@Schema(
        name = "TripsPlaceView",
        requiredProperties = {"id", "name", "note", "link", "sortKey", "version", "marks"})
public record PlaceView(
        UUID id,
        String name,
        LocalDate day,
        LocalTime time,
        String note,
        String link,
        double sortKey,
        int version,
        List<PlaceMarkView> marks) {}
