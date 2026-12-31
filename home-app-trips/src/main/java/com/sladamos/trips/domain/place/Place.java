package com.sladamos.trips.domain.place;

import com.sladamos.trips.domain.Version;
import com.sladamos.trips.domain.trip.TripId;

public record Place(PlaceId id, TripId tripId, PlaceDetails details, PlaceSpot spot, Version version) {

    public Place movedTo(PlaceSpot newSpot) {
        return new Place(id, tripId, details, newSpot, version.next());
    }
}
