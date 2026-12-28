package com.sladamos.sport.domain.trail;

import com.sladamos.sport.domain.exception.InvalidSportValueException;
import java.util.Optional;

public record TrackMeasures(
        int distanceMetres, int climbMetres, int descentMetres, Optional<Integer> highestMetres, TrackBounds bounds) {

    public TrackMeasures {
        highestMetres = highestMetres == null ? Optional.empty() : highestMetres;
        if (distanceMetres < 0 || climbMetres < 0 || descentMetres < 0 || bounds == null) {
            throw new InvalidSportValueException("sport.validation.track");
        }
    }
}
