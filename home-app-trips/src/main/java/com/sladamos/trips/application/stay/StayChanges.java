package com.sladamos.trips.application.stay;

import com.sladamos.trips.domain.Version;
import com.sladamos.trips.domain.stay.StayPrice;
import com.sladamos.trips.domain.trip.TripDates;
import java.time.LocalTime;
import java.util.Optional;

/** An empty optional keeps the old value; a present but empty inner optional clears it. */
public record StayChanges(
        Version version,
        Optional<String> name,
        Optional<TripDates> dates,
        Optional<Optional<LocalTime>> checkIn,
        Optional<Optional<StayPrice>> price,
        Optional<Boolean> booked,
        StayTextChanges texts) {}
