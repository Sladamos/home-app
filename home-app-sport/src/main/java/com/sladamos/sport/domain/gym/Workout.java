package com.sladamos.sport.domain.gym;

import com.sladamos.sport.domain.exception.SportRuleViolationException;
import com.sladamos.sport.domain.trash.TrashMark;
import java.time.LocalDate;

public record Workout(WorkoutId id, WorkoutDetails details, TrashMark trash) {

    public Workout changed(WorkoutDetails newDetails) {
        if (trash.isInTrash()) {
            throw new SportRuleViolationException("sport.entry.inTrash");
        }
        return new Workout(id, newDetails, trash);
    }

    public Workout trashed(LocalDate day) {
        return new Workout(id, details, trash.trashed(day));
    }

    public Workout restored() {
        return new Workout(id, details, trash.restored());
    }
}
