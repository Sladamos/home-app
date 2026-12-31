package com.sladamos.trips.application.trip;

import com.sladamos.trips.domain.place.PlaceId;
import com.sladamos.trips.domain.place.Wish;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

public record PlaceSurroundings(List<LocalDate> days, Map<PlaceId, List<Wish>> wishesByPlace) {}
