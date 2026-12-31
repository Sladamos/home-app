package com.sladamos.trips.domain.place;

import com.sladamos.trips.domain.TripLink;
import com.sladamos.trips.domain.TripText;
import java.time.LocalTime;
import java.util.Optional;

public record PlaceDetails(TripText name, Optional<LocalTime> time, TripText note, TripLink link) {

    private static final int LONGEST_NAME = 120;

    private static final int LONGEST_NOTE = 2000;

    public PlaceDetails {
        name = name.required("trips.validation.name").atMost(LONGEST_NAME);
        note = note.atMost(LONGEST_NOTE);
        time = time.map(given -> given.withSecond(0).withNano(0));
    }
}
