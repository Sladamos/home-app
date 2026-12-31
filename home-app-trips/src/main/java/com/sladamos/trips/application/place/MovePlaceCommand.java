package com.sladamos.trips.application.place;

import com.sladamos.trips.domain.Version;
import com.sladamos.trips.domain.place.PlaceId;
import com.sladamos.trips.domain.place.PlaceSpot;

public record MovePlaceCommand(PlaceId id, PlaceMove move) {

    public Version version() {
        return move.version();
    }

    public PlaceSpot spot() {
        return move.spot();
    }
}
