package com.sladamos.organizer.domain.page;

import com.sladamos.organizer.domain.exception.InvalidOrganizerValueException;
import java.util.UUID;

public record NotePageId(UUID value) {

    public NotePageId {
        if (value == null) {
            throw new InvalidOrganizerValueException("organizer.validation.pageId");
        }
    }
}
