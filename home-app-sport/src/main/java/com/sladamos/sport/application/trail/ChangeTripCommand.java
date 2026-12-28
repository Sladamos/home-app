package com.sladamos.sport.application.trail;

import com.sladamos.sport.domain.trail.TripChanges;
import com.sladamos.sport.domain.trail.TripId;

public record ChangeTripCommand(TripId id, TripChanges changes) {}
