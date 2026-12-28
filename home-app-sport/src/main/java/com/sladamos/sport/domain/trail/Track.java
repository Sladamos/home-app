package com.sladamos.sport.domain.trail;

import com.sladamos.sport.domain.exception.InvalidSportValueException;
import java.time.LocalDate;

public record Track(TrackId id, TrackMeasures measures, LocalDate storedOn) {

    public Track {
        if (id == null || measures == null || storedOn == null) {
            throw new InvalidSportValueException("sport.validation.track");
        }
    }
}
