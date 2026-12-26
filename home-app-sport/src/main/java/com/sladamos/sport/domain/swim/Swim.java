package com.sladamos.sport.domain.swim;

import com.sladamos.sport.domain.exception.SportRuleViolationException;
import com.sladamos.sport.domain.trash.TrashMark;
import java.time.LocalDate;

public record Swim(SwimId id, SwimDetails details, TrashMark trash) {

    public Swim changed(SwimDetails newDetails) {
        if (trash.isInTrash()) {
            throw new SportRuleViolationException("sport.entry.inTrash");
        }
        return new Swim(id, newDetails, trash);
    }

    public Swim trashed(LocalDate day) {
        return new Swim(id, details, trash.trashed(day));
    }

    public Swim restored() {
        return new Swim(id, details, trash.restored());
    }
}
