package com.sladamos.sport.infrastructure.backup;

import com.sladamos.sport.domain.contents.TrailContents;
import com.sladamos.sport.domain.trail.Route;
import com.sladamos.sport.domain.trail.RouteDetails;
import com.sladamos.sport.domain.trail.RouteId;
import com.sladamos.sport.domain.trail.Track;
import com.sladamos.sport.domain.trail.TrackBounds;
import com.sladamos.sport.domain.trail.TrackId;
import com.sladamos.sport.domain.trail.TrackMeasures;
import com.sladamos.sport.domain.trail.TrailDuration;
import com.sladamos.sport.domain.trail.TrailNaming;
import com.sladamos.sport.domain.trail.Trip;
import com.sladamos.sport.domain.trail.TripDetails;
import com.sladamos.sport.domain.trail.TripId;
import com.sladamos.sport.domain.trail.TripTrack;
import com.sladamos.sport.domain.trash.TrashMark;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Component;

@Component
public class TrailBackupDocumentMapper {

    public List<TrackBackupDocument> trackDocuments(TrailContents trails) {
        return trails.tracks().stream().map(this::trackDocument).toList();
    }

    public List<RouteBackupDocument> routeDocuments(TrailContents trails) {
        return trails.routes().stream().map(this::routeDocument).toList();
    }

    public List<TripBackupDocument> tripDocuments(TrailContents trails) {
        return trails.trips().stream().map(this::tripDocument).toList();
    }

    public TrailContents trailsOf(SportBackupDocument document) {
        List<Track> tracks = Optional.ofNullable(document.tracks()).orElse(List.of()).stream()
                .map(this::track)
                .toList();
        List<Route> routes = Optional.ofNullable(document.routes()).orElse(List.of()).stream()
                .map(this::route)
                .toList();
        List<Trip> trips = Optional.ofNullable(document.trips()).orElse(List.of()).stream()
                .map(this::trip)
                .toList();
        return new TrailContents(tracks, routes, trips);
    }

    private TrackBackupDocument trackDocument(Track track) {
        TrackMeasures measures = track.measures();
        TrackBounds bounds = measures.bounds();
        return new TrackBackupDocument(
                track.id().value(),
                track.storedOn(),
                measures.distanceMetres(),
                measures.climbMetres(),
                measures.descentMetres(),
                measures.highestMetres().orElse(null),
                bounds.south(),
                bounds.west(),
                bounds.north(),
                bounds.east());
    }

    private Track track(TrackBackupDocument document) {
        TrackBounds bounds = new TrackBounds(document.south(), document.west(), document.north(), document.east());
        TrackMeasures measures = new TrackMeasures(
                document.distance(),
                document.climb(),
                document.descent(),
                Optional.ofNullable(document.highest()),
                bounds);
        return new Track(new TrackId(document.id()), measures, document.storedOn());
    }

    private RouteBackupDocument routeDocument(Route route) {
        RouteDetails details = route.details();
        return new RouteBackupDocument(
                route.id().value(),
                details.kind(),
                details.naming().name(),
                details.region(),
                details.estimate().seconds().orElse(null),
                details.naming().note(),
                details.trackId().value(),
                route.trash().trashedOn().orElse(null));
    }

    private Route route(RouteBackupDocument document) {
        TrailNaming naming = new TrailNaming(document.name(), document.note());
        TrailDuration estimate = new TrailDuration(Optional.ofNullable(document.estimatedSeconds()));
        RouteDetails details =
                new RouteDetails(document.kind(), naming, document.region(), estimate, new TrackId(document.trackId()));
        TrashMark trash = new TrashMark(Optional.ofNullable(document.trashedOn()));
        return new Route(new RouteId(document.id()), details, trash);
    }

    private TripBackupDocument tripDocument(Trip trip) {
        TripDetails details = trip.details();
        return new TripBackupDocument(
                trip.id().value(),
                details.kind(),
                details.naming().name(),
                details.day(),
                details.duration().seconds().orElse(null),
                details.naming().note(),
                details.track().trackId().value(),
                details.track().routeId().map(RouteId::value).orElse(null),
                trip.trash().trashedOn().orElse(null));
    }

    private Trip trip(TripBackupDocument document) {
        TrailNaming naming = new TrailNaming(document.name(), document.note());
        TrailDuration duration = new TrailDuration(Optional.ofNullable(document.durationSeconds()));
        Optional<RouteId> routeId = Optional.ofNullable(document.routeId()).map(RouteId::new);
        TripTrack track = new TripTrack(new TrackId(document.trackId()), routeId);
        TripDetails details = new TripDetails(document.kind(), naming, document.day(), duration, track);
        TrashMark trash = new TrashMark(Optional.ofNullable(document.trashedOn()));
        return new Trip(new TripId(document.id()), details, trash);
    }
}
