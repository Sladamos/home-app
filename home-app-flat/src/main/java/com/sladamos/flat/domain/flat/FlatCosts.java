package com.sladamos.flat.domain.flat;

import com.sladamos.flat.domain.exception.InvalidFlatValueException;
import java.util.stream.IntStream;

public record FlatCosts(int rent, int administration, int utilities, int deposit, int commission) {

    public static final int HIGHEST = 10_000_000;

    public FlatCosts {
        boolean possible = IntStream.of(rent, administration, utilities, deposit, commission)
                .allMatch(amount -> amount >= 0 && amount <= HIGHEST);
        if (!possible) {
            throw new InvalidFlatValueException("flat.validation.costs");
        }
    }
}
