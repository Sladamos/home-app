package com.sladamos.organizer.domain.page;

import com.sladamos.organizer.domain.exception.InvalidOrganizerValueException;
import java.util.UUID;

public record NotePictureId(UUID value) {

    public NotePictureId {
        if (value == null) {
            throw new InvalidOrganizerValueException("organizer.validation.pictureId");
        }
    }
}
