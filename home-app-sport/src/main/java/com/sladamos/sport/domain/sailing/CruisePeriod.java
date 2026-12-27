package com.sladamos.sport.domain.sailing;

import com.sladamos.sport.domain.exception.InvalidSportValueException;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

public record CruisePeriod(LocalDate from, LocalDate to) {

    private static final int LONGEST_DAYS = 366;

    public CruisePeriod {
        if (from == null || to == null || to.isBefore(from) || ChronoUnit.DAYS.between(from, to) >= LONGEST_DAYS) {
            throw new InvalidSportValueException("sport.validation.cruisePeriod");
        }
    }

    public int days() {
        return (int) ChronoUnit.DAYS.between(from, to) + 1;
    }
}
