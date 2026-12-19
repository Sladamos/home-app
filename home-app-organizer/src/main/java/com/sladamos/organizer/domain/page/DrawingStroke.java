package com.sladamos.organizer.domain.page;

import com.sladamos.organizer.domain.exception.InvalidOrganizerValueException;
import java.util.List;

/** A line has both its ends, a circle its centre and a point on it. */
public record DrawingStroke(StrokeShape shape, StrokeStyle style, List<DrawingPoint> points) {

    private static final int POINTS_OF_A_FIGURE = 2;

    public DrawingStroke {
        if (shape == null || style == null || points == null || points.isEmpty()) {
            throw new InvalidOrganizerValueException("organizer.validation.drawing");
        }
        if (shape != StrokeShape.PEN && points.size() != POINTS_OF_A_FIGURE) {
            throw new InvalidOrganizerValueException("organizer.validation.drawing");
        }
        points = List.copyOf(points);
    }
}
