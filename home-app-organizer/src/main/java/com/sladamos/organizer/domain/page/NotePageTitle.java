package com.sladamos.organizer.domain.page;

import java.util.Locale;
import com.sladamos.organizer.domain.exception.InvalidOrganizerValueException;

public record NotePageTitle(String value) {

    public static final int MAX_LENGTH = 200;

    public NotePageTitle {
        value = value == null ? "" : value.strip();
        if (value.length() > MAX_LENGTH) {
            throw new InvalidOrganizerValueException("organizer.validation.pageTitle");
        }
    }

    public boolean contains(String words) {
        return value.toLowerCase(Locale.ROOT).contains(words.toLowerCase(Locale.ROOT));
    }
}
