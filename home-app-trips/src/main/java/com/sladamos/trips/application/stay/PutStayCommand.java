package com.sladamos.trips.application.stay;

import com.sladamos.trips.domain.stay.StayDetails;
import com.sladamos.trips.domain.stay.StayId;
import com.sladamos.trips.domain.trip.TripId;

public record PutStayCommand(StayId id, TripId tripId, StayDetails details) {}
