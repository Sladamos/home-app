package com.sladamos.organizer.domain.page;

import com.sladamos.organizer.domain.exception.InvalidOrganizerValueException;
import java.time.LocalDate;

public record NotePicture(NotePictureId id, LocalDate addedOn) {

    public NotePicture {
        if (id == null || addedOn == null) {
            throw new InvalidOrganizerValueException("organizer.validation.pictureId");
        }
    }
}
