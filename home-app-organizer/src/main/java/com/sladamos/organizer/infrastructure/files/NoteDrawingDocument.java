package com.sladamos.organizer.infrastructure.files;

import com.sladamos.organizer.domain.page.StrokeColour;
import com.sladamos.organizer.domain.page.StrokeShape;
import java.util.List;

/** Points are written as x, y, x, y and so on: a drawing has thousands of them. */
public record NoteDrawingDocument(List<StrokeDocument> strokes) {

    public record StrokeDocument(StrokeShape shape, StrokeColour colour, int width, List<Double> points) {}
}
