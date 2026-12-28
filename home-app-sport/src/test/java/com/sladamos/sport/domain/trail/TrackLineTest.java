package com.sladamos.sport.domain.trail;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.sladamos.sport.domain.exception.InvalidSportValueException;
import java.util.List;
import java.util.Optional;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;

class TrackLineTest {

    @Test
    void measuresTheDistanceAlongTheEarth() {
        TrackLine line = new TrackLine(List.of(point(50, 20, 200), point(51, 20, 200)));

        assertThat(line.measures().distanceMetres()).isEqualTo(111195);
    }

    @Test
    void countsClimbAndDescentOnlyWhereBothHeightsAreKnown() {
        TrackPoint unknown = new TrackPoint(49.2, 19.9, Optional.empty());
        TrackLine line = new TrackLine(List.of(
                point(49.1, 19.9, 1000),
                point(49.11, 19.9, 1200),
                unknown,
                point(49.12, 19.9, 1500),
                point(49.13, 19.9, 1350)));

        TrackMeasures measures = line.measures();

        assertThat(measures.climbMetres()).isEqualTo(200);
        assertThat(measures.descentMetres()).isEqualTo(150);
        assertThat(measures.highestMetres()).contains(1500);
    }

    @Test
    void knowsNoHighestPointWithoutHeights() {
        TrackLine line = new TrackLine(
                List.of(new TrackPoint(49.1, 19.9, Optional.empty()), new TrackPoint(49.2, 19.8, Optional.empty())));

        TrackMeasures measures = line.measures();

        assertThat(measures.highestMetres()).isEmpty();
        assertThat(measures.climbMetres()).isZero();
        assertThat(measures.bounds()).isEqualTo(new TrackBounds(49.1, 19.8, 49.2, 19.9));
        assertThat(line.lacksHeights()).isTrue();
    }

    @Test
    void keepsAtMost2000PointsWithTheFirstAndTheLast() {
        List<TrackPoint> points = IntStream.range(0, 5001)
                .mapToObj(index -> point(49 + index * 0.0001, 19.9, 1000))
                .toList();

        TrackLine simplified = new TrackLine(points).simplified();

        assertThat(simplified.points()).hasSize(2000);
        assertThat(simplified.points().getFirst()).isEqualTo(points.getFirst());
        assertThat(simplified.points().getLast()).isEqualTo(points.getLast());
    }

    @Test
    void leavesAShortLineAsItIs() {
        List<TrackPoint> points = IntStream.range(0, 2000)
                .mapToObj(index -> point(49 + index * 0.0001, 19.9, 1000))
                .toList();
        TrackLine line = new TrackLine(points);

        assertThat(line.simplified()).isSameAs(line);
    }

    @Test
    void refusesALineOfFewerThanTwoPoints() {
        assertThatThrownBy(() -> new TrackLine(List.of(point(49, 19, 100))))
                .isInstanceOf(InvalidSportValueException.class)
                .hasMessage("sport.validation.trackPoints");
        assertThatThrownBy(() -> new TrackLine(null)).isInstanceOf(InvalidSportValueException.class);
    }

    @Test
    void refusesAPointOutsideTheEarth() {
        assertThat(point(90, 180, -500).latitude()).isEqualTo(90);
        assertThat(point(-90, -180, 9000).longitude()).isEqualTo(-180);
        assertThatThrownBy(() -> point(90.0001, 19, 100)).hasMessage("sport.validation.trackPoint");
        assertThatThrownBy(() -> point(49, 180.0001, 100)).hasMessage("sport.validation.trackPoint");
        assertThatThrownBy(() -> point(49, 19, 9001)).hasMessage("sport.validation.trackPoint");
        assertThatThrownBy(() -> point(49, 19, -501)).hasMessage("sport.validation.trackPoint");
        assertThatThrownBy(() -> new TrackPoint(Double.NaN, 19, Optional.empty()))
                .hasMessage("sport.validation.trackPoint");
    }

    private TrackPoint point(double latitude, double longitude, double elevation) {
        return new TrackPoint(latitude, longitude, Optional.of(elevation));
    }
}
