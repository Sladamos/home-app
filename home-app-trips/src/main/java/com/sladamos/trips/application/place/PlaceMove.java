package com.sladamos.trips.application.place;

import com.sladamos.trips.domain.Version;
import com.sladamos.trips.domain.place.PlaceSpot;

public record PlaceMove(Version version, PlaceSpot spot) {}
