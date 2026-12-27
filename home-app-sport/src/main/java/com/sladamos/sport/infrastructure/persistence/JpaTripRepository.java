package com.sladamos.sport.infrastructure.persistence;

import com.sladamos.sport.domain.exception.SportNotFoundException;
import com.sladamos.sport.domain.trail.Trip;
import com.sladamos.sport.domain.trail.TripId;
import com.sladamos.sport.domain.trail.TripRepository;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Repository;

@Repository
public class JpaTripRepository implements TripRepository {

    private final TripJpaEntityRepository tripJpaEntityRepository;
    private final TrailPersistenceMapper trailPersistenceMapper;

    public JpaTripRepository(
            TripJpaEntityRepository tripJpaEntityRepository, TrailPersistenceMapper trailPersistenceMapper) {
        this.tripJpaEntityRepository = tripJpaEntityRepository;
        this.trailPersistenceMapper = trailPersistenceMapper;
    }

    @Override
    public List<Trip> all() {
        return tripJpaEntityRepository.findAllByOrderByDoneOnDescEntryNumberDesc().stream()
                .map(trailPersistenceMapper::toTrip)
                .toList();
    }

    @Override
    public List<Trip> active() {
        return tripJpaEntityRepository.findAllByTrashedOnIsNullOrderByDoneOnDescEntryNumberDesc().stream()
                .map(trailPersistenceMapper::toTrip)
                .toList();
    }

    @Override
    public List<Trip> trashed() {
        return tripJpaEntityRepository.findAllByTrashedOnIsNotNullOrderByTrashedOnDescEntryNumberDesc().stream()
                .map(trailPersistenceMapper::toTrip)
                .toList();
    }

    @Override
    public Optional<Trip> findById(TripId id) {
        return tripJpaEntityRepository.findById(id.value()).map(trailPersistenceMapper::toTrip);
    }

    @Override
    public Trip get(TripId id) {
        return findById(id).orElseThrow(() -> new SportNotFoundException("sport.entry.notFound"));
    }

    @Override
    public void save(Trip trip) {
        UUID id = trip.id().value();
        TripJpaEntity entity = tripJpaEntityRepository.findById(id).orElseGet(() -> new TripJpaEntity(id));
        trailPersistenceMapper.copy(trip, entity);
        tripJpaEntityRepository.saveAndFlush(entity);
    }

    @Override
    public void remove(TripId id) {
        tripJpaEntityRepository.deleteById(id.value());
        tripJpaEntityRepository.flush();
    }
}
