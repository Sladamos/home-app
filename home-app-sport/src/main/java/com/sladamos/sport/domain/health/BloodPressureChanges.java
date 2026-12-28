package com.sladamos.sport.domain.health;

import java.time.LocalDateTime;
import java.util.Optional;

public record BloodPressureChanges(Optional<LocalDateTime> measuredAt, Optional<BloodPressureReading> reading) {

    public BloodPressureDetails appliedTo(BloodPressureDetails details) {
        return new BloodPressureDetails(measuredAt.orElse(details.measuredAt()), reading.orElse(details.reading()));
    }
}
