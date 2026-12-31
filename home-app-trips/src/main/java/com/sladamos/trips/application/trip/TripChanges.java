package com.sladamos.trips.application.trip;

import com.sladamos.trips.domain.Version;
import com.sladamos.trips.domain.trip.TripDates;
import java.util.Optional;

public record TripChanges(Version version, Optional<String> place, Optional<TripDates> dates, Optional<String> note) {}
