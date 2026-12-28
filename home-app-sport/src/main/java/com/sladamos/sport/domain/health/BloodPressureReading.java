package com.sladamos.sport.domain.health;

import com.sladamos.sport.domain.exception.InvalidSportValueException;
import java.util.Optional;

public record BloodPressureReading(int systolic, int diastolic, Optional<Integer> pulse) {

    private static final int LOWEST_SYSTOLIC = 50;

    private static final int HIGHEST_SYSTOLIC = 300;

    private static final int LOWEST_DIASTOLIC = 30;

    private static final int HIGHEST_DIASTOLIC = 200;

    private static final int LOWEST_PULSE = 25;

    private static final int HIGHEST_PULSE = 250;

    public BloodPressureReading {
        pulse = pulse == null ? Optional.empty() : pulse;
        if (systolic < LOWEST_SYSTOLIC || systolic > HIGHEST_SYSTOLIC) {
            throw new InvalidSportValueException("sport.validation.systolic");
        }
        if (diastolic < LOWEST_DIASTOLIC || diastolic > HIGHEST_DIASTOLIC || diastolic >= systolic) {
            throw new InvalidSportValueException("sport.validation.diastolic");
        }
        if (pulse.filter(beats -> beats < LOWEST_PULSE || beats > HIGHEST_PULSE).isPresent()) {
            throw new InvalidSportValueException("sport.validation.pulse");
        }
    }
}
