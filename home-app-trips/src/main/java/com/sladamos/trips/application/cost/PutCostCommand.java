package com.sladamos.trips.application.cost;

import com.sladamos.trips.domain.cost.CostId;
import com.sladamos.trips.domain.trip.TripId;

public record PutCostCommand(CostId id, TripId tripId, CostEntry entry) {}
