package com.sladamos.sport.application.trail;

import com.sladamos.sport.domain.trail.TripDetails;
import com.sladamos.sport.domain.trail.TripId;

public record PutTripCommand(TripId id, TripDetails details) {}
