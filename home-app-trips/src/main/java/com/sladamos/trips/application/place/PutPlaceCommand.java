package com.sladamos.trips.application.place;

import com.sladamos.trips.domain.place.PlaceDetails;
import com.sladamos.trips.domain.place.PlaceId;
import com.sladamos.trips.domain.place.PlaceSpot;
import com.sladamos.trips.domain.trip.TripId;

public record PutPlaceCommand(PlaceId id, TripId tripId, PlaceDetails details, PlaceSpot spot) {}
