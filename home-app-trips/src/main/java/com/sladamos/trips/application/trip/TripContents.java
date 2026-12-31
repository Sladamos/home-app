package com.sladamos.trips.application.trip;

import com.sladamos.trips.domain.cost.Cost;
import com.sladamos.trips.domain.cost.Settlement;
import com.sladamos.trips.domain.place.Place;
import com.sladamos.trips.domain.place.Wish;
import com.sladamos.trips.domain.stay.Stay;
import java.util.List;

public record TripContents(
        List<Place> places, List<Wish> wishes, List<Stay> stays, List<Cost> costs, Settlement settlement) {}
