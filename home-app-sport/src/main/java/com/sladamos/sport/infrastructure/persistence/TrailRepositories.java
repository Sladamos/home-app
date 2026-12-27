package com.sladamos.sport.infrastructure.persistence;

import com.sladamos.sport.domain.contents.TrailContents;
import com.sladamos.sport.domain.trail.Route;
import com.sladamos.sport.domain.trail.RouteRepository;
import com.sladamos.sport.domain.trail.Track;
import com.sladamos.sport.domain.trail.TrackId;
import com.sladamos.sport.domain.trail.TrackRepository;
import com.sladamos.sport.domain.trail.Trip;
import com.sladamos.sport.domain.trail.TripRepository;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.springframework.stereotype.Component;

@Component
public class TrailRepositories {

    private final TrackRepository trackRepository;
    private final RouteRepository routeRepository;
    private final TripRepository tripRepository;

    public TrailRepositories(
            TrackRepository trackRepository, RouteRepository routeRepository, TripRepository tripRepository) {
        this.trackRepository = trackRepository;
        this.routeRepository = routeRepository;
        this.tripRepository = tripRepository;
    }

    public TrailContents current() {
        List<Route> routes = routeRepository.all();
        List<Trip> trips = tripRepository.all();
        Set<TrackId> used = usedTracks(routes, trips);
        List<Track> tracks = trackRepository.all().stream()
                .filter(track -> used.contains(track.id()))
                .toList();
        return new TrailContents(tracks, routes, trips);
    }

    public void saveAll(TrailContents trails) {
        trails.tracks().forEach(trackRepository::save);
        trails.routes().forEach(routeRepository::save);
        trails.trips().forEach(tripRepository::save);
    }

    private Set<TrackId> usedTracks(List<Route> routes, List<Trip> trips) {
        Stream<TrackId> byRoutes = routes.stream().map(route -> route.details().trackId());
        Stream<TrackId> byTrips =
                trips.stream().map(trip -> trip.details().track().trackId());
        return Stream.concat(byRoutes, byTrips).collect(Collectors.toSet());
    }
}
