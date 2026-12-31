package com.sladamos.trips.domain.trip;

import com.sladamos.trips.domain.TripText;

public record TripDetails(TripText place, TripDates dates, TripText note) {

    private static final int LONGEST_PLACE = 120;

    private static final int LONGEST_NOTE = 2000;

    public TripDetails {
        place = place.required("trips.validation.place").atMost(LONGEST_PLACE);
        note = note.atMost(LONGEST_NOTE);
    }
}
