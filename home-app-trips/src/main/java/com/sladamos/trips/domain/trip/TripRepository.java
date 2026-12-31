package com.sladamos.trips.domain.trip;

import com.sladamos.trips.domain.Change;
import java.util.List;
import java.util.Optional;

public interface TripRepository {

    List<Trip> all();

    Optional<Trip> find(TripId id);

    void insert(Change<Trip> change);

    boolean update(Change<Trip> change);
}
