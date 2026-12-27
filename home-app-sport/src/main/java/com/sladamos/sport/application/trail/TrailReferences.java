package com.sladamos.sport.application.trail;

import com.sladamos.sport.domain.exception.SportRuleViolationException;
import com.sladamos.sport.domain.trail.Route;
import com.sladamos.sport.domain.trail.RouteId;
import com.sladamos.sport.domain.trail.RouteRepository;
import com.sladamos.sport.domain.trail.Track;
import com.sladamos.sport.domain.trail.TrackId;
import com.sladamos.sport.domain.trail.TrackRepository;
import com.sladamos.sport.domain.trail.TripDetails;
import org.springframework.stereotype.Component;

@Component
public class TrailReferences {

    private final TrackRepository trackRepository;
    private final RouteRepository routeRepository;

    public TrailReferences(TrackRepository trackRepository, RouteRepository routeRepository) {
        this.trackRepository = trackRepository;
        this.routeRepository = routeRepository;
    }

    public Track trackOf(TrackId id) {
        return trackRepository.findById(id).orElseThrow(() -> new SportRuleViolationException("sport.track.unknown"));
    }

    public void requireKnown(TrackId id) {
        trackOf(id);
    }

    public void requireKnown(TripDetails details) {
        requireKnown(details.track().trackId());
        details.track().routeId().ifPresent(routeId -> requireRouteOfKind(routeId, details));
    }

    private void requireRouteOfKind(RouteId routeId, TripDetails details) {
        Route route = routeRepository
                .findById(routeId)
                .filter(found -> found.details().kind() == details.kind())
                .orElseThrow(() -> new SportRuleViolationException("sport.route.unknown"));
        if (route.trash().isInTrash()) {
            throw new SportRuleViolationException("sport.route.unknown");
        }
    }
}
