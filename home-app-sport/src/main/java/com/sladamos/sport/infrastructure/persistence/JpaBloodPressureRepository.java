package com.sladamos.sport.infrastructure.persistence;

import com.sladamos.sport.domain.exception.SportNotFoundException;
import com.sladamos.sport.domain.health.BloodPressureId;
import com.sladamos.sport.domain.health.BloodPressureMeasurement;
import com.sladamos.sport.domain.health.BloodPressureRepository;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Repository;

@Repository
public class JpaBloodPressureRepository implements BloodPressureRepository {

    private final BloodPressureJpaEntityRepository bloodPressureJpaEntityRepository;
    private final BloodPressurePersistenceMapper bloodPressurePersistenceMapper;

    public JpaBloodPressureRepository(
            BloodPressureJpaEntityRepository bloodPressureJpaEntityRepository,
            BloodPressurePersistenceMapper bloodPressurePersistenceMapper) {
        this.bloodPressureJpaEntityRepository = bloodPressureJpaEntityRepository;
        this.bloodPressurePersistenceMapper = bloodPressurePersistenceMapper;
    }

    @Override
    public List<BloodPressureMeasurement> all() {
        return bloodPressureJpaEntityRepository.findAllByOrderByMeasuredAtDescEntryNumberDesc().stream()
                .map(bloodPressurePersistenceMapper::toBloodPressure)
                .toList();
    }

    @Override
    public List<BloodPressureMeasurement> active() {
        return bloodPressureJpaEntityRepository.findAllByTrashedOnIsNullOrderByMeasuredAtDescEntryNumberDesc().stream()
                .map(bloodPressurePersistenceMapper::toBloodPressure)
                .toList();
    }

    @Override
    public List<BloodPressureMeasurement> trashed() {
        return bloodPressureJpaEntityRepository
                .findAllByTrashedOnIsNotNullOrderByTrashedOnDescEntryNumberDesc()
                .stream()
                .map(bloodPressurePersistenceMapper::toBloodPressure)
                .toList();
    }

    @Override
    public Optional<BloodPressureMeasurement> findById(BloodPressureId id) {
        return bloodPressureJpaEntityRepository
                .findById(id.value())
                .map(bloodPressurePersistenceMapper::toBloodPressure);
    }

    @Override
    public BloodPressureMeasurement get(BloodPressureId id) {
        return findById(id).orElseThrow(() -> new SportNotFoundException("sport.entry.notFound"));
    }

    @Override
    public void save(BloodPressureMeasurement measurement) {
        UUID id = measurement.id().value();
        BloodPressureJpaEntity entity =
                bloodPressureJpaEntityRepository.findById(id).orElseGet(() -> new BloodPressureJpaEntity(id));
        bloodPressurePersistenceMapper.copy(measurement, entity);
        bloodPressureJpaEntityRepository.saveAndFlush(entity);
    }

    @Override
    public void remove(BloodPressureId id) {
        bloodPressureJpaEntityRepository.deleteById(id.value());
        bloodPressureJpaEntityRepository.flush();
    }
}
