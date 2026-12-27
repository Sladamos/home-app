package com.sladamos.sport.infrastructure.web;

import static org.assertj.core.api.Assertions.assertThat;

import com.sladamos.sport.domain.trail.TrackPoint;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class ValhallaShapesTest {

    private final ValhallaShapes valhallaShapes = new ValhallaShapes();

    @Test
    void readsAShapeWrittenWithSixDecimalPlaces() {
        assertThat(valhallaShapes.pointsOf("_ne~|A_mnbe@~oR~qy@"))
                .containsExactly(
                        new TrackPoint(49.27, 19.98, Optional.empty()),
                        new TrackPoint(49.26, 19.95, Optional.empty()));
    }

    @Test
    void readsPointsWestAndSouthOfZero() {
        assertThat(valhallaShapes.pointsOf("~xsq_A~gcweC"))
                .containsExactly(new TrackPoint(-33.86, -70.65, Optional.empty()));
    }

    @Test
    void readsNothingFromAnEmptyShape() {
        assertThat(valhallaShapes.pointsOf("")).isEmpty();
    }
}
