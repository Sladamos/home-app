package com.sladamos.organizer.domain.page;

import com.sladamos.organizer.domain.exception.InvalidOrganizerValueException;
import java.util.List;

public record NoteDrawingContent(List<DrawingStroke> strokes) {

    public static final int MOST_POINTS = 100_000;

    public NoteDrawingContent {
        if (strokes == null || strokes.isEmpty()) {
            throw new InvalidOrganizerValueException("organizer.validation.drawing");
        }
        strokes = List.copyOf(strokes);
        int points =
                strokes.stream().map(DrawingStroke::points).mapToInt(List::size).sum();
        if (points > MOST_POINTS) {
            throw new InvalidOrganizerValueException("organizer.validation.drawingSize");
        }
    }
}
