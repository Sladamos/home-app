package com.sladamos.sport.application.trail;

import com.sladamos.sport.application.PutOutcome;
import com.sladamos.sport.domain.trail.Route;
import com.sladamos.sport.domain.trail.RouteDetails;
import com.sladamos.sport.domain.trail.RouteId;
import com.sladamos.sport.domain.trail.RouteRepository;
import com.sladamos.sport.domain.trail.Track;
import com.sladamos.sport.domain.trash.TrashMark;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class SportRouteService {

    private final RouteRepository routeRepository;
    private final TrailReferences trailReferences;
    private final TrailViewMapper trailViewMapper;

    public SportRouteService(
            RouteRepository routeRepository, TrailReferences trailReferences, TrailViewMapper trailViewMapper) {
        this.routeRepository = routeRepository;
        this.trailReferences = trailReferences;
        this.trailViewMapper = trailViewMapper;
    }

    @Transactional(readOnly = true)
    public List<RouteView> all() {
        return routeRepository.active().stream().map(this::viewOf).toList();
    }

    @Transactional(readOnly = true)
    public RouteView route(RouteId id) {
        Route route = routeRepository.get(id);
        return viewOf(route);
    }

    public PutOutcome put(PutRouteCommand command) {
        trailReferences.requireKnown(command.details().trackId());
        Optional<Route> existing = routeRepository.findById(command.id());
        Route route = existing.map(known -> known.changed(command.details()))
                .orElseGet(() -> new Route(command.id(), command.details(), new TrashMark(Optional.empty())));
        routeRepository.save(route);
        return existing.isPresent() ? PutOutcome.ALREADY_EXISTED : PutOutcome.CREATED;
    }

    public void change(ChangeRouteCommand command) {
        Route route = routeRepository.get(command.id());
        RouteDetails details = command.changes().appliedTo(route.details());
        trailReferences.requireKnown(details.trackId());
        Route changed = route.changed(details);
        routeRepository.save(changed);
    }

    private RouteView viewOf(Route route) {
        Track track = trailReferences.trackOf(route.details().trackId());
        return trailViewMapper.routeViewOf(route, track);
    }
}
