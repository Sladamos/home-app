package com.sladamos.sport.domain.trail;

import com.sladamos.sport.domain.exception.InvalidSportValueException;
import java.util.UUID;

public record TrackId(UUID value) {

    public TrackId {
        if (value == null) {
            throw new InvalidSportValueException("sport.validation.track");
        }
    }
}
