package com.sladamos.sport.domain.trail;

import java.util.List;
import java.util.Optional;

public interface TripRepository {

    List<Trip> all();

    List<Trip> active();

    List<Trip> trashed();

    Optional<Trip> findById(TripId id);

    Trip get(TripId id);

    void save(Trip route);

    void remove(TripId id);
}
