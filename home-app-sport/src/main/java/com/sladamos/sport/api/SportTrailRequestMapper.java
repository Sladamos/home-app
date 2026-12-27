package com.sladamos.sport.api;

import com.sladamos.sport.api.request.PatchRouteRequest;
import com.sladamos.sport.api.request.PatchTripRequest;
import com.sladamos.sport.api.request.PutRouteRequest;
import com.sladamos.sport.api.request.PutTrackRequest;
import com.sladamos.sport.api.request.PutTripRequest;
import com.sladamos.sport.api.request.RoutingRequest;
import com.sladamos.sport.api.request.TrackPointRequest;
import com.sladamos.sport.application.trail.ChangeRouteCommand;
import com.sladamos.sport.application.trail.ChangeTripCommand;
import com.sladamos.sport.application.trail.PutRouteCommand;
import com.sladamos.sport.application.trail.PutTrackCommand;
import com.sladamos.sport.application.trail.PutTripCommand;
import com.sladamos.sport.application.trail.RouteAlongCommand;
import com.sladamos.sport.domain.exception.InvalidSportValueException;
import com.sladamos.sport.domain.trail.RouteChanges;
import com.sladamos.sport.domain.trail.RouteDetails;
import com.sladamos.sport.domain.trail.RouteId;
import com.sladamos.sport.domain.trail.TrackId;
import com.sladamos.sport.domain.trail.TrackLine;
import com.sladamos.sport.domain.trail.TrackPoint;
import com.sladamos.sport.domain.trail.TrailDuration;
import com.sladamos.sport.domain.trail.TrailNaming;
import com.sladamos.sport.domain.trail.TripChanges;
import com.sladamos.sport.domain.trail.TripDetails;
import com.sladamos.sport.domain.trail.TripId;
import com.sladamos.sport.domain.trail.TripTrack;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Component;

@Component
public class SportTrailRequestMapper {

    public PutTrackCommand putTrackCommand(TrackId id, PutTrackRequest request) {
        TrackLine line = lineOf(request.points());
        return new PutTrackCommand(id, line);
    }

    public RouteAlongCommand routeAlongCommand(RoutingRequest request) {
        TrackLine waypoints = lineOf(request.waypoints());
        if (request.kind() == null) {
            throw new InvalidSportValueException("sport.validation.trailKind");
        }
        return new RouteAlongCommand(request.kind(), waypoints);
    }

    public TrackLine lineOf(List<TrackPointRequest> points) {
        List<TrackPoint> trackPoints = Optional.ofNullable(points).orElse(List.of()).stream()
                .map(this::pointOf)
                .toList();
        return new TrackLine(trackPoints);
    }

    public PutRouteCommand putRouteCommand(RouteId id, PutRouteRequest request) {
        TrailNaming naming = new TrailNaming(request.name(), request.note());
        TrailDuration estimate = new TrailDuration(Optional.ofNullable(request.estimatedSeconds()));
        RouteDetails details =
                new RouteDetails(request.kind(), naming, request.region(), estimate, trackIdOf(request.trackId()));
        return new PutRouteCommand(id, details);
    }

    public ChangeRouteCommand changeRouteCommand(RouteId id, PatchRouteRequest request) {
        RouteChanges changes = new RouteChanges(
                Optional.ofNullable(request.name()),
                Optional.ofNullable(request.note()),
                Optional.ofNullable(request.region()),
                Optional.ofNullable(request.estimatedSeconds()).map(this::durationOf),
                Optional.ofNullable(request.trackId()).map(TrackId::new));
        return new ChangeRouteCommand(id, changes);
    }

    public PutTripCommand putTripCommand(TripId id, PutTripRequest request) {
        TrailNaming naming = new TrailNaming(request.name(), request.note());
        TrailDuration duration = new TrailDuration(Optional.ofNullable(request.durationSeconds()));
        Optional<RouteId> routeId = Optional.ofNullable(request.routeId()).map(RouteId::new);
        TripTrack track = new TripTrack(trackIdOf(request.trackId()), routeId);
        TripDetails details = new TripDetails(request.kind(), naming, request.day(), duration, track);
        return new PutTripCommand(id, details);
    }

    public ChangeTripCommand changeTripCommand(TripId id, PatchTripRequest request) {
        TripChanges changes = new TripChanges(
                Optional.ofNullable(request.name()),
                Optional.ofNullable(request.note()),
                Optional.ofNullable(request.day()),
                Optional.ofNullable(request.durationSeconds()).map(this::durationOf),
                Optional.ofNullable(request.trackId()).map(TrackId::new));
        return new ChangeTripCommand(id, changes);
    }

    private TrailDuration durationOf(Integer seconds) {
        return new TrailDuration(Optional.of(seconds));
    }

    private TrackId trackIdOf(UUID id) {
        if (id == null) {
            throw new InvalidSportValueException("sport.validation.track");
        }
        return new TrackId(id);
    }

    private TrackPoint pointOf(TrackPointRequest request) {
        if (request == null || request.latitude() == null || request.longitude() == null) {
            throw new InvalidSportValueException("sport.validation.trackPoint");
        }
        return new TrackPoint(request.latitude(), request.longitude(), Optional.ofNullable(request.elevation()));
    }
}
