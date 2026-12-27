package com.sladamos.sport.domain.trail;

import com.sladamos.sport.domain.exception.InvalidSportValueException;

public record TrackFile(TrackId id, byte[] content) {

    public TrackFile {
        if (id == null || content == null || content.length == 0) {
            throw new InvalidSportValueException("sport.validation.track");
        }
    }
}
