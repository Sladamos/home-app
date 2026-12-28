package com.sladamos.sport.domain.trail;

import com.sladamos.sport.domain.exception.InvalidSportValueException;

public record TrailNaming(String name, String note) {

    public static final int LONGEST_NAME = 100;
    public static final int LONGEST_NOTE = 1000;

    public TrailNaming {
        name = name == null ? "" : name.strip();
        note = note == null ? "" : note.strip();
        if (name.isEmpty() || name.length() > LONGEST_NAME) {
            throw new InvalidSportValueException("sport.validation.trailName");
        }
        if (note.length() > LONGEST_NOTE) {
            throw new InvalidSportValueException("sport.validation.trailNote");
        }
    }
}
