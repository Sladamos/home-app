package com.sladamos.sport.infrastructure.persistence;

import com.sladamos.sport.domain.exception.SportNotFoundException;
import com.sladamos.sport.domain.sailing.Cruise;
import com.sladamos.sport.domain.sailing.CruiseId;
import com.sladamos.sport.domain.sailing.CruiseRepository;
import com.sladamos.sport.domain.sailing.LogbookEntryId;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Repository;

@Repository
public class JpaCruiseRepository implements CruiseRepository {

    private final CruiseJpaEntityRepository cruiseJpaEntityRepository;
    private final SailingPersistenceMapper sailingPersistenceMapper;

    public JpaCruiseRepository(
            CruiseJpaEntityRepository cruiseJpaEntityRepository, SailingPersistenceMapper sailingPersistenceMapper) {
        this.cruiseJpaEntityRepository = cruiseJpaEntityRepository;
        this.sailingPersistenceMapper = sailingPersistenceMapper;
    }

    @Override
    public List<Cruise> all() {
        return cruiseJpaEntityRepository.findAllByOrderByStartsOnDescEntryNumberDesc().stream()
                .map(sailingPersistenceMapper::toCruise)
                .toList();
    }

    @Override
    public List<Cruise> active() {
        return cruiseJpaEntityRepository.findAllByTrashedOnIsNullOrderByStartsOnDescEntryNumberDesc().stream()
                .map(sailingPersistenceMapper::toCruise)
                .toList();
    }

    @Override
    public List<Cruise> trashed() {
        return cruiseJpaEntityRepository.findAllByTrashedOnIsNotNullOrderByTrashedOnDescEntryNumberDesc().stream()
                .map(sailingPersistenceMapper::toCruise)
                .toList();
    }

    @Override
    public Optional<Cruise> findById(CruiseId id) {
        return cruiseJpaEntityRepository.findById(id.value()).map(sailingPersistenceMapper::toCruise);
    }

    @Override
    public Cruise get(CruiseId id) {
        return findById(id).orElseThrow(() -> new SportNotFoundException("sport.entry.notFound"));
    }

    @Override
    public Optional<CruiseId> holderOf(LogbookEntryId entryId) {
        return cruiseJpaEntityRepository.findHolderOf(entryId.value()).map(CruiseId::new);
    }

    @Override
    public void save(Cruise cruise) {
        UUID id = cruise.id().value();
        CruiseJpaEntity entity = cruiseJpaEntityRepository.findById(id).orElseGet(() -> new CruiseJpaEntity(id));
        sailingPersistenceMapper.copy(cruise, entity);
        cruiseJpaEntityRepository.saveAndFlush(entity);
    }

    @Override
    public void remove(CruiseId id) {
        cruiseJpaEntityRepository.deleteById(id.value());
        cruiseJpaEntityRepository.flush();
    }
}
