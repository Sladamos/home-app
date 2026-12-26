package com.sladamos.sport.domain.health;

import com.sladamos.sport.domain.exception.InvalidSportValueException;

public record Weight(int grams) {

    private static final int LIGHTEST = 20_000;

    private static final int HEAVIEST = 400_000;

    public Weight {
        if (grams < LIGHTEST || grams > HEAVIEST) {
            throw new InvalidSportValueException("sport.validation.weight");
        }
    }
}
