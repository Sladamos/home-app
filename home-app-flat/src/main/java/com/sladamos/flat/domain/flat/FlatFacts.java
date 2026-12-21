package com.sladamos.flat.domain.flat;

import com.sladamos.flat.domain.exception.InvalidFlatValueException;
import java.math.BigDecimal;
import java.util.Optional;

public record FlatFacts(
        Optional<BigDecimal> size, Optional<Integer> rooms, Optional<Integer> floor, Optional<Integer> commuteMinutes) {

    private static final BigDecimal LARGEST_SIZE = BigDecimal.valueOf(1000);

    private static final int MOST_ROOMS = 30;

    private static final int LOWEST_FLOOR = -2;

    private static final int HIGHEST_FLOOR = 100;

    private static final int LONGEST_COMMUTE = 600;

    public FlatFacts {
        boolean possible = size.stream().allMatch(value -> value.signum() > 0 && value.compareTo(LARGEST_SIZE) <= 0)
                && rooms.stream().allMatch(value -> value > 0 && value <= MOST_ROOMS)
                && floor.stream().allMatch(value -> value >= LOWEST_FLOOR && value <= HIGHEST_FLOOR)
                && commuteMinutes.stream().allMatch(value -> value >= 0 && value <= LONGEST_COMMUTE);
        if (!possible) {
            throw new InvalidFlatValueException("flat.validation.facts");
        }
    }
}
