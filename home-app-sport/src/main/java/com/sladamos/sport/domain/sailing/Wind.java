package com.sladamos.sport.domain.sailing;

import com.sladamos.sport.domain.exception.InvalidSportValueException;

public record Wind(int force, WindDirection direction) {

    private static final int STRONGEST = 9;

    public Wind {
        if (force < 0 || force > STRONGEST || direction == null) {
            throw new InvalidSportValueException("sport.validation.wind");
        }
    }
}
