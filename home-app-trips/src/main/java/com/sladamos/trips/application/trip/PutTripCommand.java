package com.sladamos.trips.application.trip;

import com.sladamos.trips.domain.trip.TripDetails;
import com.sladamos.trips.domain.trip.TripId;

public record PutTripCommand(TripId id, TripDetails details) {}
