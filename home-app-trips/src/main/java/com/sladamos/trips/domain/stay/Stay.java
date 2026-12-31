package com.sladamos.trips.domain.stay;

import com.sladamos.trips.domain.Version;
import com.sladamos.trips.domain.trip.TripId;

public record Stay(StayId id, TripId tripId, StayDetails details, Version version) {}
