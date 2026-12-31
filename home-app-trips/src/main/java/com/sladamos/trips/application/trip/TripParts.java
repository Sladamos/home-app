package com.sladamos.trips.application.trip;

import com.sladamos.trips.domain.cost.CostRepository;
import com.sladamos.trips.domain.place.PlaceRepository;
import com.sladamos.trips.domain.stay.StayRepository;
import org.springframework.stereotype.Component;

/** The repositories of everything that belongs to a trip. */
@Component
public class TripParts {

    private final PlaceRepository placeRepository;
    private final StayRepository stayRepository;
    private final CostRepository costRepository;

    public TripParts(PlaceRepository placeRepository, StayRepository stayRepository, CostRepository costRepository) {
        this.placeRepository = placeRepository;
        this.stayRepository = stayRepository;
        this.costRepository = costRepository;
    }

    public PlaceRepository placeRepository() {
        return placeRepository;
    }

    public StayRepository stayRepository() {
        return stayRepository;
    }

    public CostRepository costRepository() {
        return costRepository;
    }
}
