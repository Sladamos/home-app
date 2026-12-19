package com.sladamos.organizer.domain.note;

import com.sladamos.organizer.domain.exception.InvalidOrganizerValueException;
import java.util.UUID;

public record StickyNoteId(UUID value) {

    public StickyNoteId {
        if (value == null) {
            throw new InvalidOrganizerValueException("organizer.validation.noteId");
        }
    }
}
