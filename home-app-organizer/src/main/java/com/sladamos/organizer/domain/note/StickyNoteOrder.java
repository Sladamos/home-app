package com.sladamos.organizer.domain.note;

import com.sladamos.organizer.domain.exception.InvalidOrganizerValueException;
import java.util.List;

public record StickyNoteOrder(List<StickyNoteId> noteIds) {

    public StickyNoteOrder {
        noteIds = List.copyOf(noteIds);
        if (noteIds.stream().distinct().count() != noteIds.size()) {
            throw new InvalidOrganizerValueException("organizer.validation.noteOrder");
        }
    }
}
