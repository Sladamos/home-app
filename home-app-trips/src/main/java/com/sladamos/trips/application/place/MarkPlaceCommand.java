package com.sladamos.trips.application.place;

import com.sladamos.trips.domain.place.PlaceId;

public record MarkPlaceCommand(PlaceId id, PlaceMarks marks) {}
