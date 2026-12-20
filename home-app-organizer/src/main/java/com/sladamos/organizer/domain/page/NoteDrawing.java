package com.sladamos.organizer.domain.page;

import com.sladamos.organizer.domain.exception.InvalidOrganizerValueException;
import java.time.LocalDate;

public record NoteDrawing(NoteDrawingId id, LocalDate addedOn) {

    public NoteDrawing {
        if (id == null || addedOn == null) {
            throw new InvalidOrganizerValueException("organizer.validation.drawingId");
        }
    }
}
