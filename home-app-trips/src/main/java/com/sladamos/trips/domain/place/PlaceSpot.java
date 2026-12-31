package com.sladamos.trips.domain.place;

import com.sladamos.trips.domain.exception.InvalidTripsValueException;
import java.time.LocalDate;
import java.util.Optional;

/** Where the place is in the plan: a day or none, and a key that orders the places of one day. */
public record PlaceSpot(Optional<LocalDate> day, double sortKey) {

    public PlaceSpot {
        if (!Double.isFinite(sortKey)) {
            throw new InvalidTripsValueException("trips.validation.position");
        }
    }
}
