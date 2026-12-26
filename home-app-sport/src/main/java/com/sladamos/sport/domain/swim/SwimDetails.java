package com.sladamos.sport.domain.swim;

import com.sladamos.sport.domain.exception.InvalidSportValueException;
import java.time.LocalDate;

public record SwimDetails(LocalDate day, SwimPlace place, SwimEffort effort, SwimStyle style, String note) {

    public static final int LONGEST_NOTE = 1000;

    public SwimDetails {
        note = note == null ? "" : note.strip();
        if (day == null) {
            throw new InvalidSportValueException("sport.validation.swimDay");
        }
        if (place == null) {
            throw new InvalidSportValueException("sport.validation.swimPlace");
        }
        if (effort == null) {
            throw new InvalidSportValueException("sport.validation.swimDistance");
        }
        if (style == null) {
            throw new InvalidSportValueException("sport.validation.swimStyle");
        }
        if (note.length() > LONGEST_NOTE) {
            throw new InvalidSportValueException("sport.validation.swimNote");
        }
    }
}
