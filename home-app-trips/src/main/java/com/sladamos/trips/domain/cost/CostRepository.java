package com.sladamos.trips.domain.cost;

import com.sladamos.trips.domain.Change;
import com.sladamos.trips.domain.trip.TripId;
import java.util.List;
import java.util.Optional;

public interface CostRepository {

    List<Cost> ofTrip(TripId tripId);

    List<Cost> ofLiveTrips();

    Optional<Cost> find(CostId id);

    void insert(Change<Cost> change);

    boolean update(Change<Cost> change);
}
