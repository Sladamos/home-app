package com.sladamos.sport.infrastructure.persistence;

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
import java.util.Optional;
import org.springframework.stereotype.Component;

@Component
public class TrailPersistenceMapper {

    public Track toTrack(TrackJpaEntity entity) {
        TrackBounds bounds = new TrackBounds(entity.getSouth(), entity.getWest(), entity.getNorth(), entity.getEast());
        TrackMeasures measures = new TrackMeasures(
                entity.getDistanceMetres(),
                entity.getClimbMetres(),
                entity.getDescentMetres(),
                Optional.ofNullable(entity.getHighestMetres()),
                bounds);
        return new Track(new TrackId(entity.getId()), measures, entity.getStoredOn());
    }

    public void copy(Track track, TrackJpaEntity entity) {
        TrackMeasures measures = track.measures();
        TrackBounds bounds = measures.bounds();
        entity.setStoredOn(track.storedOn());
        entity.setDistanceMetres(measures.distanceMetres());
        entity.setClimbMetres(measures.climbMetres());
        entity.setDescentMetres(measures.descentMetres());
        entity.setHighestMetres(measures.highestMetres().orElse(null));
        entity.setSouth(bounds.south());
        entity.setWest(bounds.west());
        entity.setNorth(bounds.north());
        entity.setEast(bounds.east());
    }

    public Route toRoute(RouteJpaEntity entity) {
        TrailNaming naming = new TrailNaming(entity.getName(), entity.getNote());
        TrailDuration estimate = new TrailDuration(Optional.ofNullable(entity.getEstimatedSeconds()));
        RouteDetails details = new RouteDetails(
                entity.getKind(), naming, entity.getRegion(), estimate, new TrackId(entity.getTrackId()));
        TrashMark trash = new TrashMark(Optional.ofNullable(entity.getTrashedOn()));
        return new Route(new RouteId(entity.getId()), details, trash);
    }

    public void copy(Route route, RouteJpaEntity entity) {
        RouteDetails details = route.details();
        entity.setKind(details.kind());
        entity.setName(details.naming().name());
        entity.setNote(details.naming().note());
        entity.setRegion(details.region());
        entity.setEstimatedSeconds(details.estimate().seconds().orElse(null));
        entity.setTrackId(details.trackId().value());
        entity.setTrashedOn(route.trash().trashedOn().orElse(null));
    }

    public Trip toTrip(TripJpaEntity entity) {
        TrailNaming naming = new TrailNaming(entity.getName(), entity.getNote());
        TrailDuration duration = new TrailDuration(Optional.ofNullable(entity.getDurationSeconds()));
        Optional<RouteId> routeId = Optional.ofNullable(entity.getRouteId()).map(RouteId::new);
        TripTrack track = new TripTrack(new TrackId(entity.getTrackId()), routeId);
        TripDetails details = new TripDetails(entity.getKind(), naming, entity.getDoneOn(), duration, track);
        TrashMark trash = new TrashMark(Optional.ofNullable(entity.getTrashedOn()));
        return new Trip(new TripId(entity.getId()), details, trash);
    }

    public void copy(Trip trip, TripJpaEntity entity) {
        TripDetails details = trip.details();
        entity.setKind(details.kind());
        entity.setName(details.naming().name());
        entity.setNote(details.naming().note());
        entity.setDoneOn(details.day());
        entity.setDurationSeconds(details.duration().seconds().orElse(null));
        entity.setTrackId(details.track().trackId().value());
        entity.setRouteId(details.track().routeId().map(RouteId::value).orElse(null));
        entity.setTrashedOn(trip.trash().trashedOn().orElse(null));
    }
}
