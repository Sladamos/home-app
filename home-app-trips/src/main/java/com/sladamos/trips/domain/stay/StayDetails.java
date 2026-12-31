package com.sladamos.trips.domain.stay;

import com.sladamos.trips.domain.TripText;
import com.sladamos.trips.domain.trip.TripDates;
import java.time.LocalTime;
import java.util.Optional;

public record StayDetails(
        TripText name,
        TripDates dates,
        Optional<LocalTime> checkIn,
        Optional<StayPrice> price,
        boolean booked,
        StayAddress address,
        TripText note) {

    private static final int LONGEST_NAME = 120;

    private static final int LONGEST_NOTE = 2000;

    public StayDetails {
        name = name.required("trips.validation.name").atMost(LONGEST_NAME);
        note = note.atMost(LONGEST_NOTE);
        checkIn = checkIn.map(given -> given.withSecond(0).withNano(0));
    }
}
