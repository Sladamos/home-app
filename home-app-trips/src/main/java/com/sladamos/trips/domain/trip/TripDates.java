package com.sladamos.trips.domain.trip;

import com.sladamos.trips.domain.exception.InvalidTripsValueException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public record TripDates(Optional<LocalDate> startsOn, Optional<LocalDate> endsOn) {

    private static final int LONGEST_DAYS = 366;

    public TripDates {
        endsOn = startsOn.isEmpty() ? Optional.empty() : endsOn.or(() -> startsOn);
        if (startsOn.isPresent() && endsOn.get().isBefore(startsOn.get())) {
            throw new InvalidTripsValueException("trips.validation.dates");
        }
        if (startsOn.isPresent() && startsOn.get().plusDays(LONGEST_DAYS).isBefore(endsOn.get())) {
            throw new InvalidTripsValueException("trips.validation.dates");
        }
    }

    public TripStatus statusOn(LocalDate today) {
        if (startsOn.isEmpty()) {
            return TripStatus.IDEA;
        }
        return endsOn.get().isBefore(today) ? TripStatus.PAST : TripStatus.PLANNED;
    }

    public List<LocalDate> days() {
        List<LocalDate> days = new ArrayList<>();
        startsOn.ifPresent(first -> first.datesUntil(endsOn.get().plusDays(1)).forEach(days::add));
        return days;
    }
}
