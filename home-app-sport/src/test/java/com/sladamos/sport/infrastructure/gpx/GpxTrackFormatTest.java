package com.sladamos.sport.infrastructure.gpx;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.sladamos.sport.domain.exception.InvalidSportValueException;
import com.sladamos.sport.domain.trail.ImportedTrack;
import com.sladamos.sport.domain.trail.TrackLine;
import com.sladamos.sport.domain.trail.TrackPoint;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class GpxTrackFormatTest {

    private final GpxTrackFormat gpxTrackFormat = new GpxTrackFormat();

    @Test
    void readsTheTrackItsNameDayAndDuration() {
        String gpx = "<?xml version=\"1.0\"?><gpx version=\"1.1\" xmlns=\"http://www.topografix.com/GPX/1/1\">"
                + "<trk><name>Giewont z Kuźnic</name><trkseg>"
                + "<trkpt lat=\"49.2700\" lon=\"19.9800\"><ele>1010.5</ele><time>2026-08-14T05:00:00Z</time></trkpt>"
                + "<trkpt lat=\"49.2500\" lon=\"19.9330\"><time>2026-08-14T08:30:00Z</time></trkpt>"
                + "</trkseg></trk></gpx>";

        ImportedTrack imported = gpxTrackFormat.read(bytes(gpx));

        assertThat(imported.name()).contains("Giewont z Kuźnic");
        assertThat(imported.day()).contains(LocalDate.of(2026, 8, 14));
        assertThat(imported.durationSeconds()).contains(12600);
        assertThat(imported.line().points())
                .containsExactly(
                        new TrackPoint(49.27, 19.98, Optional.of(1010.5)),
                        new TrackPoint(49.25, 19.933, Optional.empty()));
    }

    @Test
    void readsAPlannedRouteWhenThereIsNoTrack() {
        String gpx = "<gpx version=\"1.0\"><rte><name>Plan</name>"
                + "<rtept lat=\"50\" lon=\"20\"/><rtept lat=\"50.1\" lon=\"20.1\"/></rte></gpx>";

        ImportedTrack imported = gpxTrackFormat.read(bytes(gpx));

        assertThat(imported.name()).contains("Plan");
        assertThat(imported.day()).isEmpty();
        assertThat(imported.durationSeconds()).isEmpty();
        assertThat(imported.line().points()).hasSize(2);
    }

    @Test
    void writesAFileItReadsBack() {
        TrackLine line = new TrackLine(List.of(
                new TrackPoint(49.123456, 19.654321, Optional.of(1234.5)),
                new TrackPoint(49.2, 19.7, Optional.empty())));

        TrackLine read = gpxTrackFormat.line(gpxTrackFormat.write(line));

        assertThat(read).isEqualTo(line);
    }

    @Test
    void refusesFilesThatAreNoTrack() {
        String entities = "<?xml version=\"1.0\"?><!DOCTYPE gpx [<!ENTITY x SYSTEM \"file:///etc/passwd\">]>"
                + "<gpx><trk><trkseg><trkpt lat=\"1\" lon=\"1\"><name>&x;</name></trkpt>"
                + "<trkpt lat=\"2\" lon=\"2\"/></trkseg></trk></gpx>";

        assertThatThrownBy(() -> gpxTrackFormat.read(bytes(entities)))
                .isInstanceOf(InvalidSportValueException.class)
                .hasMessage("sport.validation.gpx");
        assertThatThrownBy(() -> gpxTrackFormat.read(bytes("nie gpx"))).hasMessage("sport.validation.gpx");
        assertThatThrownBy(() -> gpxTrackFormat.read(bytes("<kml><trkpt lat=\"1\" lon=\"1\"/></kml>")))
                .hasMessage("sport.validation.gpx");
        assertThatThrownBy(() -> gpxTrackFormat.read(bytes("<gpx><trk><trkseg><trkpt lat=\"x\" lon=\"1\"/>"
                        + "<trkpt lat=\"1\" lon=\"1\"/></trkseg></trk></gpx>")))
                .hasMessage("sport.validation.gpx");
        assertThatThrownBy(() -> gpxTrackFormat.read(
                        bytes("<gpx><trk><trkseg><trkpt lat=\"1\" lon=\"1\"/>" + "</trkseg></trk></gpx>")))
                .hasMessage("sport.validation.trackPoints");
    }

    private byte[] bytes(String text) {
        return text.getBytes(StandardCharsets.UTF_8);
    }
}
