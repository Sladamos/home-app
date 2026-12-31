package com.sladamos.trips.application;

import com.sladamos.trips.domain.person.PersonId;
import java.util.Optional;

/** Who sits at this HomeApp, and in whose trips. */
public record TripsSeat(TripsSide side, PersonId me, Optional<String> hostName) {

    public boolean isGuest() {
        return side == TripsSide.GUEST;
    }
}
