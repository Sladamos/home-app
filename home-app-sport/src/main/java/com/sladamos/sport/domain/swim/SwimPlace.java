package com.sladamos.sport.domain.swim;

import com.sladamos.sport.domain.exception.InvalidSportValueException;
import java.util.Optional;

public record SwimPlace(String name, Optional<Integer> poolLength) {

    public static final int LONGEST_NAME = 100;

    private static final int SHORTEST_POOL = 10;

    private static final int LONGEST_POOL = 100;

    public SwimPlace {
        name = name == null ? "" : name.strip();
        poolLength = poolLength == null ? Optional.empty() : poolLength;
        if (name.length() > LONGEST_NAME) {
            throw new InvalidSportValueException("sport.validation.swimPlace");
        }
        if (poolLength
                .filter(length -> length < SHORTEST_POOL || length > LONGEST_POOL)
                .isPresent()) {
            throw new InvalidSportValueException("sport.validation.poolLength");
        }
    }
}
