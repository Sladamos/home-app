package com.sladamos.organizer.domain.page;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.sladamos.organizer.domain.exception.InvalidOrganizerValueException;
import java.util.Collections;
import java.util.List;
import org.junit.jupiter.api.Test;

class NoteDrawingContentTest {

    private static final DrawingPoint CORNER = new DrawingPoint(0, 0);
    private static final DrawingPoint MIDDLE = new DrawingPoint(400.5, 180);
    private static final StrokeStyle THIN_INK = new StrokeStyle(StrokeColour.INK, 3);

    @Test
    void keepsStrokesInTheOrderTheyWereDrawn() {
        DrawingStroke dot = new DrawingStroke(StrokeShape.PEN, THIN_INK, List.of(CORNER));
        DrawingStroke line = new DrawingStroke(StrokeShape.LINE, THIN_INK, List.of(CORNER, MIDDLE));

        assertThat(new NoteDrawingContent(List.of(dot, line)).strokes()).containsExactly(dot, line);
    }

    @Test
    void refusesADrawingWithNothingOnIt() {
        assertThatThrownBy(() -> new NoteDrawingContent(List.of())).isInstanceOf(InvalidOrganizerValueException.class);
        assertThatThrownBy(() -> new NoteDrawingContent(null)).isInstanceOf(InvalidOrganizerValueException.class);
    }

    @Test
    void refusesADrawingThatIsTooLarge() {
        List<DrawingPoint> most = Collections.nCopies(NoteDrawingContent.MOST_POINTS, CORNER);
        DrawingStroke largest = new DrawingStroke(StrokeShape.PEN, THIN_INK, most);
        DrawingStroke dot = new DrawingStroke(StrokeShape.PEN, THIN_INK, List.of(CORNER));

        assertThat(new NoteDrawingContent(List.of(largest)).strokes()).hasSize(1);
        assertThatThrownBy(() -> new NoteDrawingContent(List.of(largest, dot)))
                .isInstanceOf(InvalidOrganizerValueException.class)
                .hasMessage("organizer.validation.drawingSize");
    }

    @Test
    void needsTwoPointsForALineAndACircle() {
        List<DrawingPoint> three = List.of(CORNER, MIDDLE, CORNER);

        for (StrokeShape shape : List.of(StrokeShape.LINE, StrokeShape.CIRCLE)) {
            assertThat(new DrawingStroke(shape, THIN_INK, List.of(CORNER, MIDDLE)).points())
                    .hasSize(2);
            assertThatThrownBy(() -> new DrawingStroke(shape, THIN_INK, List.of(CORNER)))
                    .isInstanceOf(InvalidOrganizerValueException.class);
            assertThatThrownBy(() -> new DrawingStroke(shape, THIN_INK, three))
                    .isInstanceOf(InvalidOrganizerValueException.class);
        }
    }

    @Test
    void refusesStrokesThatCannotBeShown() {
        assertThatThrownBy(() -> new DrawingStroke(StrokeShape.PEN, THIN_INK, List.of()))
                .isInstanceOf(InvalidOrganizerValueException.class);
        assertThatThrownBy(() -> new StrokeStyle(StrokeColour.INK, 0))
                .isInstanceOf(InvalidOrganizerValueException.class);
        assertThatThrownBy(() -> new StrokeStyle(StrokeColour.INK, 101))
                .isInstanceOf(InvalidOrganizerValueException.class);
        assertThatThrownBy(() -> new StrokeStyle(null, 3)).isInstanceOf(InvalidOrganizerValueException.class);
        assertThatThrownBy(() -> new DrawingPoint(Double.NaN, 0)).isInstanceOf(InvalidOrganizerValueException.class);
        assertThatThrownBy(() -> new DrawingPoint(0, 10_001)).isInstanceOf(InvalidOrganizerValueException.class);
    }
}
