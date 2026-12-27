package com.sladamos.sport.infrastructure.persistence;

import com.sladamos.sport.domain.exception.SportNotFoundException;
import com.sladamos.sport.domain.trail.Track;
import com.sladamos.sport.domain.trail.TrackId;
import com.sladamos.sport.domain.trail.TrackRepository;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Repository;

@Repository
public class JpaTrackRepository implements TrackRepository {

    private final TrackJpaEntityRepository trackJpaEntityRepository;
    private final TrailPersistenceMapper trailPersistenceMapper;

    public JpaTrackRepository(
            TrackJpaEntityRepository trackJpaEntityRepository, TrailPersistenceMapper trailPersistenceMapper) {
        this.trackJpaEntityRepository = trackJpaEntityRepository;
        this.trailPersistenceMapper = trailPersistenceMapper;
    }

    @Override
    public List<Track> all() {
        return trackJpaEntityRepository.findAll().stream()
                .map(trailPersistenceMapper::toTrack)
                .toList();
    }

    @Override
    public Optional<Track> findById(TrackId id) {
        return trackJpaEntityRepository.findById(id.value()).map(trailPersistenceMapper::toTrack);
    }

    @Override
    public Track get(TrackId id) {
        return findById(id).orElseThrow(() -> new SportNotFoundException("sport.track.notFound"));
    }

    @Override
    public void save(Track track) {
        UUID id = track.id().value();
        TrackJpaEntity entity = trackJpaEntityRepository.findById(id).orElseGet(() -> new TrackJpaEntity(id));
        trailPersistenceMapper.copy(track, entity);
        trackJpaEntityRepository.saveAndFlush(entity);
    }

    @Override
    public void remove(TrackId id) {
        trackJpaEntityRepository.deleteById(id.value());
        trackJpaEntityRepository.flush();
    }

    @Override
    public List<Track> unusedStoredBefore(LocalDate day) {
        return trackJpaEntityRepository.findUnusedStoredBefore(day).stream()
                .map(trailPersistenceMapper::toTrack)
                .toList();
    }
}
