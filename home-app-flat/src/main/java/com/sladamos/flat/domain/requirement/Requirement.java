package com.sladamos.flat.domain.requirement;

import com.sladamos.flat.domain.exception.InvalidFlatValueException;
import java.util.Optional;

public record Requirement(Criterion criterion, int weight, boolean required, Optional<Integer> limit) {

    private static final int HEAVIEST = 5;

    private static final int HIGHEST_LIMIT = 1_000_000;

    public Requirement {
        boolean possible = weight >= 0
                && weight <= HEAVIEST
                && limit.isPresent() == criterion.isLimited()
                && limit.stream().allMatch(value -> value > 0 && value <= HIGHEST_LIMIT);
        if (!possible) {
            throw new InvalidFlatValueException("flat.validation.requirement");
        }
    }
}
