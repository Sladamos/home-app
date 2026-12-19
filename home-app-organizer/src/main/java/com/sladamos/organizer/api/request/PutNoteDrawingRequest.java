package com.sladamos.organizer.api.request;

import com.sladamos.organizer.domain.page.StrokeColour;
import com.sladamos.organizer.domain.page.StrokeShape;
import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;

@Schema(name = "OrganizerPutNoteDrawingRequest")
public record PutNoteDrawingRequest(List<StrokeRequest> strokes) {

    @Schema(name = "OrganizerStrokeRequest")
    public record StrokeRequest(StrokeShape shape, StrokeColour colour, Integer width, List<PointRequest> points) {}

    @Schema(name = "OrganizerPointRequest")
    public record PointRequest(Double x, Double y) {}
}
