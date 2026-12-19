package com.sladamos.organizer.domain.note;

import com.sladamos.organizer.domain.exception.InvalidOrganizerValueException;

public record StickyNoteContent(String text, NoteColour colour) {

    public static final int MAX_LENGTH = 1000;

    public StickyNoteContent {
        text = text == null
                ? ""
                : text.replace("\r\n", "\n").replace('\r', '\n').strip();
        if (text.isEmpty() || text.length() > MAX_LENGTH) {
            throw new InvalidOrganizerValueException("organizer.validation.noteText");
        }
        if (colour == null) {
            throw new InvalidOrganizerValueException("organizer.validation.noteColour");
        }
    }
}
