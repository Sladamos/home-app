package com.sladamos.sport.application.trail;

import com.sladamos.sport.domain.trail.ImportedTrack;
import com.sladamos.sport.domain.trail.Route;
import com.sladamos.sport.domain.trail.RouteDetails;
import com.sladamos.sport.domain.trail.RouteId;
import com.sladamos.sport.domain.trail.Track;
import com.sladamos.sport.domain.trail.TrackBounds;
import com.sladamos.sport.domain.trail.TrackLine;
import com.sladamos.sport.domain.trail.TrackMeasures;
import com.sladamos.sport.domain.trail.TrackPoint;
import com.sladamos.sport.domain.trail.Trip;
import com.sladamos.sport.domain.trail.TripDetails;
import com.sladamos.sport.domain.trash.TrashMark;
import java.util.List;
import org.springframework.stereotype.Component;

@Component
public class TrailViewMapper {

    public TrackView trackViewOf(Track track) {
        TrackMeasures measures = track.measures();
        TrackBounds bounds = measures.bounds();
        TrackBoundsView boundsView = new TrackBoundsView(bounds.south(), bounds.west(), bounds.north(), bounds.east());
        return new TrackView(
                track.id().value(),
                measures.distanceMetres(),
                measures.climbMetres(),
                measures.descentMetres(),
                measures.highestMetres().orElse(null),
                boundsView);
    }

    public List<TrackPointView> pointViewsOf(TrackLine line) {
        return line.points().stream().map(this::pointViewOf).toList();
    }

    public ImportedTrackView importedViewOf(ImportedTrack imported) {
        return new ImportedTrackView(
                pointViewsOf(imported.line()),
                imported.name().orElse(null),
                imported.day().orElse(null),
                imported.durationSeconds().orElse(null));
    }

    public RouteView routeViewOf(Route route, Track track) {
        RouteDetails details = route.details();
        return new RouteView(
                route.id().value(),
                details.kind(),
                details.naming().name(),
                details.region(),
                details.estimate().seconds().orElse(null),
                details.naming().note(),
                trackViewOf(track));
    }

    public TripView tripViewOf(Trip trip, Track track) {
        TripDetails details = trip.details();
        return new TripView(
                trip.id().value(),
                details.kind(),
                details.naming().name(),
                details.day(),
                details.duration().seconds().orElse(null),
                details.naming().note(),
                trackViewOf(track),
                details.track().routeId().map(RouteId::value).orElse(null));
    }

    public TrashedRouteView trashedRouteViewOf(Route route, Track track) {
        RouteDetails details = route.details();
        TrashMark trash = route.trash();
        return new TrashedRouteView(
                route.id().value(),
                details.kind(),
                details.naming().name(),
                details.region(),
                track.measures().distanceMetres(),
                trash.trashedOn().orElseThrow(),
                trash.purgedOn().orElseThrow());
    }

    public TrashedTripView trashedTripViewOf(Trip trip, Track track) {
        TripDetails details = trip.details();
        TrashMark trash = trip.trash();
        return new TrashedTripView(
                trip.id().value(),
                details.kind(),
                details.naming().name(),
                details.day(),
                track.measures().distanceMetres(),
                trash.trashedOn().orElseThrow(),
                trash.purgedOn().orElseThrow());
    }

    private TrackPointView pointViewOf(TrackPoint point) {
        return new TrackPointView(
                point.latitude(), point.longitude(), point.elevation().orElse(null));
    }
}
