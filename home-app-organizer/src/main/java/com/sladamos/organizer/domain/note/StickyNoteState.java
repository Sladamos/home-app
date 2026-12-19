package com.sladamos.organizer.domain.note;

import com.sladamos.organizer.domain.exception.InvalidOrganizerValueException;
import java.time.LocalDate;
import java.util.Optional;

public record StickyNoteState(long position, LocalDate addedOn, Optional<LocalDate> trashedOn) {

    public StickyNoteState {
        if (addedOn == null) {
            throw new InvalidOrganizerValueException("organizer.validation.noteDay");
        }
    }
}
