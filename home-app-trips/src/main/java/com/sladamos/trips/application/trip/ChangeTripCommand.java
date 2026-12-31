package com.sladamos.trips.application.trip;

import com.sladamos.trips.domain.trip.TripId;

public record ChangeTripCommand(TripId id, TripChanges changes) {}
