package com.sladamos.sport.domain.contents;

import com.sladamos.sport.domain.exception.InvalidSportValueException;
import com.sladamos.sport.domain.trail.Route;
import com.sladamos.sport.domain.trail.RouteId;
import com.sladamos.sport.domain.trail.Track;
import com.sladamos.sport.domain.trail.TrackId;
import com.sladamos.sport.domain.trail.Trip;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

public record TrailContents(List<Track> tracks, List<Route> routes, List<Trip> trips) {

    public TrailContents {
        tracks = tracks == null ? List.of() : List.copyOf(tracks);
        routes = routes == null ? List.of() : List.copyOf(routes);
        trips = trips == null ? List.of() : List.copyOf(trips);
        if (!knownTracks(tracks).containsAll(usedTracks(routes, trips))
                || !knownRoutes(routes).containsAll(followedRoutes(trips))) {
            throw new InvalidSportValueException("sport.validation.contents");
        }
    }

    private Set<TrackId> knownTracks(List<Track> all) {
        return all.stream().map(Track::id).collect(Collectors.toSet());
    }

    private Set<TrackId> usedTracks(List<Route> allRoutes, List<Trip> allTrips) {
        Stream<TrackId> byRoutes =
                allRoutes.stream().map(route -> route.details().trackId());
        Stream<TrackId> byTrips =
                allTrips.stream().map(trip -> trip.details().track().trackId());
        return Stream.concat(byRoutes, byTrips).collect(Collectors.toSet());
    }

    private Set<RouteId> knownRoutes(List<Route> all) {
        return all.stream().map(Route::id).collect(Collectors.toSet());
    }

    private Set<RouteId> followedRoutes(List<Trip> all) {
        return all.stream()
                .flatMap(trip -> trip.details().track().routeId().stream())
                .collect(Collectors.toSet());
    }
}
