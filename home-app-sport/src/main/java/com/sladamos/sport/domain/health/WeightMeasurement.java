package com.sladamos.sport.domain.health;

import com.sladamos.sport.domain.exception.SportRuleViolationException;
import com.sladamos.sport.domain.trash.TrashMark;
import java.time.LocalDate;

public record WeightMeasurement(WeightId id, WeightDetails details, TrashMark trash) {

    public WeightMeasurement changed(WeightDetails newDetails) {
        if (trash.isInTrash()) {
            throw new SportRuleViolationException("sport.entry.inTrash");
        }
        return new WeightMeasurement(id, newDetails, trash);
    }

    public WeightMeasurement trashed(LocalDate day) {
        return new WeightMeasurement(id, details, trash.trashed(day));
    }

    public WeightMeasurement restored() {
        return new WeightMeasurement(id, details, trash.restored());
    }

    public boolean takesTheDayOf(WeightMeasurement other) {
        return !id.equals(other.id())
                && !trash.isInTrash()
                && !other.trash().isInTrash()
                && details.day().equals(other.details().day());
    }
}
