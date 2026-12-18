package com.sladamos.organizer.domain.phone;

import com.sladamos.organizer.domain.exception.InvalidOrganizerValueException;
import java.util.UUID;

public record PhoneTaskId(UUID value) {

    public PhoneTaskId {
        if (value == null) {
            throw new InvalidOrganizerValueException("organizer.validation.phoneTaskId");
        }
    }
}
