package com.sladamos.sport.domain.sailing;

import com.sladamos.sport.domain.exception.InvalidSportValueException;
import java.time.LocalDateTime;
import java.util.Optional;

public record LogbookNote(LocalDateTime at, Wind wind, Optional<Integer> course, String text) {

    public static final int LONGEST_TEXT = 1000;
    private static final int FULL_CIRCLE = 360;

    public LogbookNote {
        course = course == null ? Optional.empty() : course;
        text = text == null ? "" : text.strip();
        if (at == null) {
            throw new InvalidSportValueException("sport.validation.logbookTime");
        }
        if (wind == null) {
            throw new InvalidSportValueException("sport.validation.wind");
        }
        if (course.filter(degrees -> degrees < 0 || degrees >= FULL_CIRCLE).isPresent()) {
            throw new InvalidSportValueException("sport.validation.course");
        }
        if (text.isEmpty() || text.length() > LONGEST_TEXT) {
            throw new InvalidSportValueException("sport.validation.logbookText");
        }
    }
}
