package com.sladamos.organizer.infrastructure.files;

import com.sladamos.organizer.domain.exception.InvalidOrganizerValueException;
import com.sladamos.organizer.domain.page.DrawingPoint;
import com.sladamos.organizer.domain.page.DrawingStroke;
import com.sladamos.organizer.domain.page.NoteDrawingContent;
import com.sladamos.organizer.domain.page.StrokeStyle;
import com.sladamos.organizer.infrastructure.files.NoteDrawingDocument.StrokeDocument;
import java.util.List;
import java.util.stream.IntStream;
import java.util.stream.Stream;
import org.springframework.stereotype.Component;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;

@Component
public class NoteDrawingFileFormat {

    private static final int NUMBERS_OF_A_POINT = 2;

    private final ObjectMapper objectMapper;

    public NoteDrawingFileFormat(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    public byte[] write(NoteDrawingContent content) {
        List<StrokeDocument> strokes =
                content.strokes().stream().map(this::document).toList();
        return objectMapper.writeValueAsBytes(new NoteDrawingDocument(strokes));
    }

    public NoteDrawingContent read(byte[] file) {
        NoteDrawingDocument document = parsed(file);
        List<DrawingStroke> strokes = Stream.ofNullable(document.strokes())
                .flatMap(List::stream)
                .map(this::stroke)
                .toList();
        return new NoteDrawingContent(strokes);
    }

    private NoteDrawingDocument parsed(byte[] file) {
        try {
            return objectMapper.readValue(file, NoteDrawingDocument.class);
        } catch (JacksonException exception) {
            throw new InvalidOrganizerValueException("organizer.validation.drawing");
        }
    }

    private StrokeDocument document(DrawingStroke stroke) {
        List<Double> points = stroke.points().stream()
                .flatMap(point -> Stream.of(point.x(), point.y()))
                .toList();
        return new StrokeDocument(
                stroke.shape(), stroke.style().colour(), stroke.style().width(), points);
    }

    private DrawingStroke stroke(StrokeDocument document) {
        List<Double> numbers =
                Stream.ofNullable(document.points()).flatMap(List::stream).toList();
        List<DrawingPoint> points = IntStream.range(0, numbers.size() / NUMBERS_OF_A_POINT)
                .map(point -> point * NUMBERS_OF_A_POINT)
                .mapToObj(x -> new DrawingPoint(numbers.get(x), numbers.get(x + 1)))
                .toList();
        StrokeStyle style = new StrokeStyle(document.colour(), document.width());
        return new DrawingStroke(document.shape(), style, points);
    }
}
