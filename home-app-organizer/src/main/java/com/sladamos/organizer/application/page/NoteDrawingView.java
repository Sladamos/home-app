package com.sladamos.organizer.application.page;

import com.sladamos.organizer.domain.page.StrokeColour;
import com.sladamos.organizer.domain.page.StrokeShape;
import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;

@Schema(
        name = "OrganizerNoteDrawingView",
        requiredProperties = {"strokes"})
public record NoteDrawingView(List<StrokeView> strokes) {

    @Schema(
            name = "OrganizerStrokeView",
            requiredProperties = {"shape", "colour", "width", "points"})
    public record StrokeView(StrokeShape shape, StrokeColour colour, int width, List<PointView> points) {}

    @Schema(
            name = "OrganizerPointView",
            requiredProperties = {"x", "y"})
    public record PointView(double x, double y) {}
}
