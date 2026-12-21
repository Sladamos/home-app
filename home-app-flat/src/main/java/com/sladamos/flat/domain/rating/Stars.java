package com.sladamos.flat.domain.rating;

import com.sladamos.flat.domain.exception.InvalidFlatValueException;

public record Stars(int value) {

    private static final int MOST = 5;

    public Stars {
        if (value < 0 || value > MOST) {
            throw new InvalidFlatValueException("flat.validation.rating");
        }
    }
}
