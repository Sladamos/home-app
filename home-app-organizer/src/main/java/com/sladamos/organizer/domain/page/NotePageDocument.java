package com.sladamos.organizer.domain.page;

import com.sladamos.organizer.domain.exception.InvalidOrganizerValueException;

public record NotePageDocument(String json, String text) {

    public static final int MAX_LENGTH = 1_000_000;

    public NotePageDocument {
        if (json == null || text == null) {
            throw new InvalidOrganizerValueException("organizer.validation.pageDocument");
        }
        if (json.length() > MAX_LENGTH) {
            throw new InvalidOrganizerValueException("organizer.validation.pageSize");
        }
    }
}
