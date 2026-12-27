package com.sladamos.sport.domain.trail;

import com.sladamos.sport.domain.exception.SportRuleViolationException;
import com.sladamos.sport.domain.trash.TrashMark;
import java.time.LocalDate;

public record Trip(TripId id, TripDetails details, TrashMark trash) {

    public Trip changed(TripDetails newDetails) {
        if (trash.isInTrash()) {
            throw new SportRuleViolationException("sport.entry.inTrash");
        }
        return new Trip(id, newDetails, trash);
    }

    public Trip trashed(LocalDate day) {
        return new Trip(id, details, trash.trashed(day));
    }

    public Trip restored() {
        return new Trip(id, details, trash.restored());
    }

    public Trip withoutRoute() {
        return new Trip(id, details.withoutRoute(), trash);
    }
}
