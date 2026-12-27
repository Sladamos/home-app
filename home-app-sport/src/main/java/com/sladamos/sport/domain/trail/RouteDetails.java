package com.sladamos.sport.domain.trail;

import com.sladamos.sport.domain.exception.InvalidSportValueException;

public record RouteDetails(TrailKind kind, TrailNaming naming, String region, TrailDuration estimate, TrackId trackId) {

    public static final int LONGEST_REGION = 100;

    public RouteDetails {
        region = region == null ? "" : region.strip();
        if (kind == null) {
            throw new InvalidSportValueException("sport.validation.trailKind");
        }
        if (naming == null) {
            throw new InvalidSportValueException("sport.validation.trailName");
        }
        if (region.length() > LONGEST_REGION) {
            throw new InvalidSportValueException("sport.validation.routeRegion");
        }
        if (estimate == null) {
            throw new InvalidSportValueException("sport.validation.trailDuration");
        }
        if (trackId == null) {
            throw new InvalidSportValueException("sport.validation.track");
        }
    }
}
