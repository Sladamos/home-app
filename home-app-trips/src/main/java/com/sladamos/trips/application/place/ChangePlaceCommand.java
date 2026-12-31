package com.sladamos.trips.application.place;

import com.sladamos.trips.domain.place.PlaceId;

public record ChangePlaceCommand(PlaceId id, PlaceChanges changes) {}
