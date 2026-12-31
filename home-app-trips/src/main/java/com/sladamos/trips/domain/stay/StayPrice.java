package com.sladamos.trips.domain.stay;

import com.sladamos.trips.domain.exception.InvalidTripsValueException;

/** In grosze. */
public record StayPrice(long grosze) {

    private static final long HIGHEST = 100_000_000_00L;

    public StayPrice {
        if (grosze < 0 || grosze > HIGHEST) {
            throw new InvalidTripsValueException("trips.validation.price");
        }
    }
}
