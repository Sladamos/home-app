package com.sladamos.organizer.domain.task;

import com.sladamos.organizer.domain.exception.InvalidOrganizerValueException;
import java.util.Optional;

public record NextDue(NextDueChoice choice, Optional<TaskDue> due) {

    public NextDue {
        if (choice == null || due == null || (choice == NextDueChoice.CHOSEN) != due.isPresent()) {
            throw new InvalidOrganizerValueException("organizer.validation.nextDue");
        }
    }
}
