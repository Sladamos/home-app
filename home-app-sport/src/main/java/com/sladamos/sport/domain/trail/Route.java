package com.sladamos.sport.domain.trail;

import com.sladamos.sport.domain.exception.SportRuleViolationException;
import com.sladamos.sport.domain.trash.TrashMark;
import java.time.LocalDate;

public record Route(RouteId id, RouteDetails details, TrashMark trash) {

    public Route changed(RouteDetails newDetails) {
        if (trash.isInTrash()) {
            throw new SportRuleViolationException("sport.entry.inTrash");
        }
        return new Route(id, newDetails, trash);
    }

    public Route trashed(LocalDate day) {
        return new Route(id, details, trash.trashed(day));
    }

    public Route restored() {
        return new Route(id, details, trash.restored());
    }
}
