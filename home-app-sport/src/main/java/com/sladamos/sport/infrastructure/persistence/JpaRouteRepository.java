package com.sladamos.sport.infrastructure.persistence;

import com.sladamos.sport.domain.exception.SportNotFoundException;
import com.sladamos.sport.domain.trail.Route;
import com.sladamos.sport.domain.trail.RouteId;
import com.sladamos.sport.domain.trail.RouteRepository;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Repository;

@Repository
public class JpaRouteRepository implements RouteRepository {

    private final RouteJpaEntityRepository routeJpaEntityRepository;
    private final TrailPersistenceMapper trailPersistenceMapper;

    public JpaRouteRepository(
            RouteJpaEntityRepository routeJpaEntityRepository, TrailPersistenceMapper trailPersistenceMapper) {
        this.routeJpaEntityRepository = routeJpaEntityRepository;
        this.trailPersistenceMapper = trailPersistenceMapper;
    }

    @Override
    public List<Route> all() {
        return routeJpaEntityRepository.findAllByOrderByEntryNumberAsc().stream()
                .map(trailPersistenceMapper::toRoute)
                .toList();
    }

    @Override
    public List<Route> active() {
        return routeJpaEntityRepository.findAllByTrashedOnIsNullOrderByEntryNumberAsc().stream()
                .map(trailPersistenceMapper::toRoute)
                .toList();
    }

    @Override
    public List<Route> trashed() {
        return routeJpaEntityRepository.findAllByTrashedOnIsNotNullOrderByTrashedOnDescEntryNumberDesc().stream()
                .map(trailPersistenceMapper::toRoute)
                .toList();
    }

    @Override
    public Optional<Route> findById(RouteId id) {
        return routeJpaEntityRepository.findById(id.value()).map(trailPersistenceMapper::toRoute);
    }

    @Override
    public Route get(RouteId id) {
        return findById(id).orElseThrow(() -> new SportNotFoundException("sport.entry.notFound"));
    }

    @Override
    public void save(Route route) {
        UUID id = route.id().value();
        RouteJpaEntity entity = routeJpaEntityRepository.findById(id).orElseGet(() -> new RouteJpaEntity(id));
        trailPersistenceMapper.copy(route, entity);
        routeJpaEntityRepository.saveAndFlush(entity);
    }

    @Override
    public void remove(RouteId id) {
        routeJpaEntityRepository.deleteById(id.value());
        routeJpaEntityRepository.flush();
    }
}
