package com.sladamos.sport.domain.health;

import com.sladamos.sport.domain.exception.InvalidSportValueException;
import java.time.LocalDateTime;

public record BloodPressureDetails(LocalDateTime measuredAt, BloodPressureReading reading) {

    public BloodPressureDetails {
        if (measuredAt == null) {
            throw new InvalidSportValueException("sport.validation.bloodPressureTime");
        }
        if (reading == null) {
            throw new InvalidSportValueException("sport.validation.systolic");
        }
    }
}
