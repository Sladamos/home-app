package com.sladamos.organizer.application.page;

import com.sladamos.organizer.application.page.NoteDrawingView.PointView;
import com.sladamos.organizer.application.page.NoteDrawingView.StrokeView;
import com.sladamos.organizer.domain.page.DrawingStroke;
import com.sladamos.organizer.domain.page.NoteDrawingContent;
import java.util.List;
import org.springframework.stereotype.Component;

@Component
public class NoteDrawingViewMapper {

    public NoteDrawingView viewOf(NoteDrawingContent content) {
        List<StrokeView> strokes =
                content.strokes().stream().map(this::strokeView).toList();
        return new NoteDrawingView(strokes);
    }

    private StrokeView strokeView(DrawingStroke stroke) {
        List<PointView> points = stroke.points().stream()
                .map(point -> new PointView(point.x(), point.y()))
                .toList();
        return new StrokeView(
                stroke.shape(), stroke.style().colour(), stroke.style().width(), points);
    }
}
