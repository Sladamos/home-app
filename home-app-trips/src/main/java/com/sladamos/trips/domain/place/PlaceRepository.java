package com.sladamos.trips.domain.place;

import com.sladamos.trips.domain.Change;
import com.sladamos.trips.domain.trip.TripId;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public interface PlaceRepository {

    List<Place> ofTrip(TripId tripId);

    Map<TripId, Integer> countsByTrip();

    Optional<Place> find(PlaceId id);

    void insert(Change<Place> change);

    boolean update(Change<Place> change);

    List<Wish> wishesOf(TripId tripId);

    void mark(Wish wish);
}
