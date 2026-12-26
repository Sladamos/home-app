package com.sladamos.sport.infrastructure.persistence;

import com.sladamos.sport.domain.exception.SportNotFoundException;
import com.sladamos.sport.domain.swim.Swim;
import com.sladamos.sport.domain.swim.SwimId;
import com.sladamos.sport.domain.swim.SwimRepository;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Repository;

@Repository
public class JpaSwimRepository implements SwimRepository {

    private final SwimJpaEntityRepository swimJpaEntityRepository;
    private final SwimPersistenceMapper swimPersistenceMapper;

    public JpaSwimRepository(
            SwimJpaEntityRepository swimJpaEntityRepository, SwimPersistenceMapper swimPersistenceMapper) {
        this.swimJpaEntityRepository = swimJpaEntityRepository;
        this.swimPersistenceMapper = swimPersistenceMapper;
    }

    @Override
    public List<Swim> all() {
        return swimJpaEntityRepository.findAllByOrderBySwumOnDescEntryNumberDesc().stream()
                .map(swimPersistenceMapper::toSwim)
                .toList();
    }

    @Override
    public List<Swim> active() {
        return swimJpaEntityRepository.findAllByTrashedOnIsNullOrderBySwumOnDescEntryNumberDesc().stream()
                .map(swimPersistenceMapper::toSwim)
                .toList();
    }

    @Override
    public List<Swim> trashed() {
        return swimJpaEntityRepository.findAllByTrashedOnIsNotNullOrderByTrashedOnDescEntryNumberDesc().stream()
                .map(swimPersistenceMapper::toSwim)
                .toList();
    }

    @Override
    public Optional<Swim> findById(SwimId id) {
        return swimJpaEntityRepository.findById(id.value()).map(swimPersistenceMapper::toSwim);
    }

    @Override
    public Swim get(SwimId id) {
        return findById(id).orElseThrow(() -> new SportNotFoundException("sport.entry.notFound"));
    }

    @Override
    public void save(Swim swim) {
        UUID id = swim.id().value();
        SwimJpaEntity entity = swimJpaEntityRepository.findById(id).orElseGet(() -> new SwimJpaEntity(id));
        swimPersistenceMapper.copy(swim, entity);
        swimJpaEntityRepository.saveAndFlush(entity);
    }

    @Override
    public void remove(SwimId id) {
        swimJpaEntityRepository.deleteById(id.value());
        swimJpaEntityRepository.flush();
    }
}
