package com.sladamos.flat.domain.flat;

import com.sladamos.flat.domain.exception.InvalidFlatValueException;
import java.util.stream.IntStream;

public record FlatImpressions(int bright, int quiet, int kitchen) {

    private static final int BEST = 5;

    public FlatImpressions {
        boolean possible = IntStream.of(bright, quiet, kitchen).allMatch(mark -> mark >= 1 && mark <= BEST);
        if (!possible) {
            throw new InvalidFlatValueException("flat.validation.impressions");
        }
    }
}
