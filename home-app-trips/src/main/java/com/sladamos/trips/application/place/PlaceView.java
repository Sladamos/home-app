package com.sladamos.trips.application.place;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.UUID;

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
