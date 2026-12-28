package com.sladamos.sport.domain.trail;

import com.sladamos.sport.domain.exception.InvalidSportValueException;
import java.util.Optional;

public record TripTrack(TrackId trackId, Optional<RouteId> routeId) {

    public TripTrack {
        routeId = routeId == null ? Optional.empty() : routeId;
        if (trackId == null) {
            throw new InvalidSportValueException("sport.validation.track");
        }
    }

    public TripTrack withoutRoute() {
        return new TripTrack(trackId, Optional.empty());
    }

    public boolean follows(RouteId route) {
        return routeId.filter(route::equals).isPresent();
    }
}
