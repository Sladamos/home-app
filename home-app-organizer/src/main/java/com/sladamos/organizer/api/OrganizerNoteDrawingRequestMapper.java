package com.sladamos.organizer.api;

import com.sladamos.organizer.api.request.PutNoteDrawingRequest;
import com.sladamos.organizer.api.request.PutNoteDrawingRequest.PointRequest;
import com.sladamos.organizer.api.request.PutNoteDrawingRequest.StrokeRequest;
import com.sladamos.organizer.application.page.AddNoteDrawingCommand;
import com.sladamos.organizer.domain.exception.InvalidOrganizerValueException;
import com.sladamos.organizer.domain.page.DrawingPoint;
import com.sladamos.organizer.domain.page.DrawingStroke;
import com.sladamos.organizer.domain.page.NoteDrawingContent;
import com.sladamos.organizer.domain.page.NoteDrawingId;
import com.sladamos.organizer.domain.page.StrokeStyle;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Component;

@Component
public class OrganizerNoteDrawingRequestMapper {

    public AddNoteDrawingCommand addNoteDrawingCommand(NoteDrawingId id, PutNoteDrawingRequest request) {
        List<DrawingStroke> strokes =
                required(request.strokes()).stream().map(this::stroke).toList();
        return new AddNoteDrawingCommand(id, new NoteDrawingContent(strokes));
    }

    private DrawingStroke stroke(StrokeRequest request) {
        StrokeRequest stroke = required(request);
        Integer width = required(stroke.width());
        StrokeStyle style = new StrokeStyle(stroke.colour(), width);
        List<DrawingPoint> points =
                required(stroke.points()).stream().map(this::point).toList();
        return new DrawingStroke(stroke.shape(), style, points);
    }

    private DrawingPoint point(PointRequest request) {
        PointRequest point = required(request);
        Double x = required(point.x());
        Double y = required(point.y());
        return new DrawingPoint(x, y);
    }

    private <T> T required(T value) {
        return Optional.ofNullable(value)
                .orElseThrow(() -> new InvalidOrganizerValueException("organizer.validation.drawing"));
    }
}
