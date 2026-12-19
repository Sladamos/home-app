package com.sladamos.organizer.domain.page;

import com.sladamos.organizer.domain.exception.InvalidOrganizerValueException;
import java.util.UUID;

public record NoteDrawingId(UUID value) {

    public NoteDrawingId {
        if (value == null) {
            throw new InvalidOrganizerValueException("organizer.validation.drawingId");
        }
    }
}
