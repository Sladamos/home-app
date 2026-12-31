package com.sladamos.trips.domain.stay;

import com.sladamos.trips.domain.Change;
import com.sladamos.trips.domain.trip.TripId;
import java.util.List;
import java.util.Optional;

public interface StayRepository {

    List<Stay> ofTrip(TripId tripId);

    Optional<Stay> find(StayId id);

    void insert(Change<Stay> change);

    boolean update(Change<Stay> change);
}
