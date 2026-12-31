package com.sladamos.trips.domain.trip;

import com.sladamos.trips.domain.Version;

public record Trip(TripId id, TripDetails details, Version version) {}
