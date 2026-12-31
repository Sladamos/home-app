package com.sladamos.trips.domain.stay;

import com.sladamos.trips.domain.TripLink;
import com.sladamos.trips.domain.TripText;

public record StayAddress(TripText street, TripLink link) {

    private static final int LONGEST_ADDRESS = 300;

    public StayAddress {
        street = street.atMost(LONGEST_ADDRESS);
    }
}
