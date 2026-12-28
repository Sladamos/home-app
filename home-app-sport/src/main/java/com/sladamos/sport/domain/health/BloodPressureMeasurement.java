package com.sladamos.sport.domain.health;

import com.sladamos.sport.domain.exception.SportRuleViolationException;
import com.sladamos.sport.domain.trash.TrashMark;
import java.time.LocalDate;

public record BloodPressureMeasurement(BloodPressureId id, BloodPressureDetails details, TrashMark trash) {

    public BloodPressureMeasurement changed(BloodPressureDetails newDetails) {
        if (trash.isInTrash()) {
            throw new SportRuleViolationException("sport.entry.inTrash");
        }
        return new BloodPressureMeasurement(id, newDetails, trash);
    }

    public BloodPressureMeasurement trashed(LocalDate day) {
        return new BloodPressureMeasurement(id, details, trash.trashed(day));
    }

    public BloodPressureMeasurement restored() {
        return new BloodPressureMeasurement(id, details, trash.restored());
    }
}
