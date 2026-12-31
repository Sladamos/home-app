package com.sladamos.trips.domain.trash;

import java.time.LocalDate;
import java.util.UUID;

public record TrashedEntry(TrashItem item, String name, TrashedTrip trip, LocalDate trashedOn) {

    public record TrashedTrip(UUID id, String place) {}
}
