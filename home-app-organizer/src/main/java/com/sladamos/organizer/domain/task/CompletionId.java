package com.sladamos.organizer.domain.task;

import com.sladamos.organizer.domain.exception.InvalidOrganizerValueException;
import java.util.UUID;

public record CompletionId(UUID value) {

    public CompletionId {
        if (value == null) {
            throw new InvalidOrganizerValueException("organizer.validation.completionId");
        }
    }
}
