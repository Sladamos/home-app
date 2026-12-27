package com.sladamos.sport.application.trail;

import com.sladamos.sport.domain.trail.Route;
import com.sladamos.sport.domain.trail.RouteId;
import com.sladamos.sport.domain.trail.RouteRepository;
import com.sladamos.sport.domain.trail.Track;
import com.sladamos.sport.domain.trail.Trip;
import com.sladamos.sport.domain.trail.TripRepository;
import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class SportRouteTrashService {

    private final RouteRepository routeRepository;
    private final TripRepository tripRepository;
    private final TrailReferences trailReferences;
    private final TrailViewMapper trailViewMapper;
    private final Clock clock;

    public SportRouteTrashService(
            RouteRepository routeRepository,
            TripRepository tripRepository,
            TrailReferences trailReferences,
            TrailViewMapper trailViewMapper,
            @Qualifier("sportClock") Clock clock) {
        this.routeRepository = routeRepository;
        this.tripRepository = tripRepository;
        this.trailReferences = trailReferences;
        this.trailViewMapper = trailViewMapper;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public List<TrashedRouteView> all() {
        return routeRepository.trashed().stream().map(this::viewOf).toList();
    }

    public void moveToTrash(RouteId id) {
        Route route = routeRepository.get(id);
        LocalDate today = LocalDate.now(clock);
        Route trashed = route.trashed(today);
        routeRepository.save(trashed);
    }

    public void restore(RouteId id) {
        Route route = routeRepository.get(id);
        Route restored = route.restored();
        routeRepository.save(restored);
    }

    public void empty() {
        List<Route> trashed = routeRepository.trashed();
        trashed.stream().map(Route::id).forEach(this::remove);
    }

    public void purgeExpired() {
        LocalDate today = LocalDate.now(clock);
        List<Route> trashed = routeRepository.trashed();
        trashed.stream()
                .filter(route -> route.trash().isDueForPurge(today))
                .map(Route::id)
                .forEach(this::remove);
    }

    private void remove(RouteId id) {
        List<Trip> trips = tripRepository.all();
        trips.stream()
                .filter(trip -> trip.details().track().follows(id))
                .map(Trip::withoutRoute)
                .forEach(tripRepository::save);
        routeRepository.remove(id);
    }

    private TrashedRouteView viewOf(Route route) {
        Track track = trailReferences.trackOf(route.details().trackId());
        return trailViewMapper.trashedRouteViewOf(route, track);
    }
}
