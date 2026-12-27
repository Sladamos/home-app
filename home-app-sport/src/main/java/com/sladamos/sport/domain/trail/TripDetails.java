package com.sladamos.sport.domain.trail;

import com.sladamos.sport.domain.exception.InvalidSportValueException;
import java.time.LocalDate;

public record TripDetails(TrailKind kind, TrailNaming naming, LocalDate day, TrailDuration duration, TripTrack track) {

    public TripDetails {
        if (kind == null) {
            throw new InvalidSportValueException("sport.validation.trailKind");
        }
        if (naming == null) {
            throw new InvalidSportValueException("sport.validation.trailName");
        }
        if (day == null) {
            throw new InvalidSportValueException("sport.validation.tripDay");
        }
        if (duration == null) {
            throw new InvalidSportValueException("sport.validation.trailDuration");
        }
        if (track == null) {
            throw new InvalidSportValueException("sport.validation.track");
        }
    }

    public TripDetails withoutRoute() {
        return new TripDetails(kind, naming, day, duration, track.withoutRoute());
    }
}
