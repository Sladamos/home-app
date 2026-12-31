package com.sladamos.trips.domain.cost;

import com.sladamos.trips.domain.Version;
import com.sladamos.trips.domain.trip.TripId;

public record Cost(CostId id, TripId tripId, CostDetails details, ExchangeRate rate, Version version) {

    public long grosze() {
        return rate.groszeOf(details.money());
    }
}
