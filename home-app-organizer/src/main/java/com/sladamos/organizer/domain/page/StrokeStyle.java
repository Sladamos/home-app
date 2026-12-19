package com.sladamos.organizer.domain.page;

import com.sladamos.organizer.domain.exception.InvalidOrganizerValueException;

public record StrokeStyle(StrokeColour colour, int width) {

    private static final int WIDEST = 100;

    public StrokeStyle {
        if (colour == null || width < 1 || width > WIDEST) {
            throw new InvalidOrganizerValueException("organizer.validation.drawing");
        }
    }
}
