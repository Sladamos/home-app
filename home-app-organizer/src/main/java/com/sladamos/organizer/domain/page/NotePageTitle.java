package com.sladamos.organizer.domain.page;

import com.sladamos.organizer.domain.exception.InvalidOrganizerValueException;

public record NotePageTitle(String value) {

    public static final int MAX_LENGTH = 200;

    public NotePageTitle {
        value = value == null ? "" : value.strip();
        if (value.length() > MAX_LENGTH) {
            throw new InvalidOrganizerValueException("organizer.validation.pageTitle");
        }
    }

    public boolean contains(SearchedWords words) {
        return words.isIn(value);
    }
}
