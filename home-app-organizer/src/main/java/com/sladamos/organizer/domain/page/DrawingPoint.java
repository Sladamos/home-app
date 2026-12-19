package com.sladamos.organizer.domain.page;

import com.sladamos.organizer.domain.exception.InvalidOrganizerValueException;

public record DrawingPoint(double x, double y) {

    private static final double FARTHEST = 10_000;

    public DrawingPoint {
        boolean near = Math.abs(x) <= FARTHEST && Math.abs(y) <= FARTHEST;
        if (!near) {
            throw new InvalidOrganizerValueException("organizer.validation.drawing");
        }
    }
}
