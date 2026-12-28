package com.sladamos.sport.infrastructure.persistence;

import com.sladamos.sport.domain.exception.SportNotFoundException;
import com.sladamos.sport.domain.health.WeightId;
import com.sladamos.sport.domain.health.WeightMeasurement;
import com.sladamos.sport.domain.health.WeightRepository;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Repository;

@Repository
public class JpaWeightRepository implements WeightRepository {

    private final WeightJpaEntityRepository weightJpaEntityRepository;
    private final WeightPersistenceMapper weightPersistenceMapper;

    public JpaWeightRepository(
            WeightJpaEntityRepository weightJpaEntityRepository, WeightPersistenceMapper weightPersistenceMapper) {
        this.weightJpaEntityRepository = weightJpaEntityRepository;
        this.weightPersistenceMapper = weightPersistenceMapper;
    }

    @Override
    public List<WeightMeasurement> all() {
        return weightJpaEntityRepository.findAllByOrderByMeasuredOnDescEntryNumberDesc().stream()
                .map(weightPersistenceMapper::toWeight)
                .toList();
    }

    @Override
    public List<WeightMeasurement> active() {
        return weightJpaEntityRepository.findAllByTrashedOnIsNullOrderByMeasuredOnDescEntryNumberDesc().stream()
                .map(weightPersistenceMapper::toWeight)
                .toList();
    }

    @Override
    public List<WeightMeasurement> trashed() {
        return weightJpaEntityRepository.findAllByTrashedOnIsNotNullOrderByTrashedOnDescEntryNumberDesc().stream()
                .map(weightPersistenceMapper::toWeight)
                .toList();
    }

    @Override
    public List<WeightMeasurement> activeOn(LocalDate day) {
        return weightJpaEntityRepository.findAllByTrashedOnIsNullAndMeasuredOn(day).stream()
                .map(weightPersistenceMapper::toWeight)
                .toList();
    }

    @Override
    public Optional<WeightMeasurement> findById(WeightId id) {
        return weightJpaEntityRepository.findById(id.value()).map(weightPersistenceMapper::toWeight);
    }

    @Override
    public WeightMeasurement get(WeightId id) {
        return findById(id).orElseThrow(() -> new SportNotFoundException("sport.entry.notFound"));
    }

    @Override
    public void save(WeightMeasurement measurement) {
        UUID id = measurement.id().value();
        WeightJpaEntity entity = weightJpaEntityRepository.findById(id).orElseGet(() -> new WeightJpaEntity(id));
        weightPersistenceMapper.copy(measurement, entity);
        weightJpaEntityRepository.saveAndFlush(entity);
    }

    @Override
    public void remove(WeightId id) {
        weightJpaEntityRepository.deleteById(id.value());
        weightJpaEntityRepository.flush();
    }
}
