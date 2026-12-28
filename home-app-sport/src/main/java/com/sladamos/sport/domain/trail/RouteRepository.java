package com.sladamos.sport.domain.trail;

import java.util.List;
import java.util.Optional;

public interface RouteRepository {

    List<Route> all();

    List<Route> active();

    List<Route> trashed();

    Optional<Route> findById(RouteId id);

    Route get(RouteId id);

    void save(Route route);

    void remove(RouteId id);
}
