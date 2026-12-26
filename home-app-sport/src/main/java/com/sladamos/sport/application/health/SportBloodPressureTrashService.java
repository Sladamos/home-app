package com.sladamos.sport.application.health;

import com.sladamos.sport.domain.health.BloodPressureId;
import com.sladamos.sport.domain.health.BloodPressureMeasurement;
import com.sladamos.sport.domain.health.BloodPressureRepository;
import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class SportBloodPressureTrashService {

    private final BloodPressureRepository bloodPressureRepository;
    private final BloodPressureViewMapper bloodPressureViewMapper;
    private final Clock clock;

    public SportBloodPressureTrashService(
            BloodPressureRepository bloodPressureRepository,
            BloodPressureViewMapper bloodPressureViewMapper,
            @Qualifier("sportClock") Clock clock) {
        this.bloodPressureRepository = bloodPressureRepository;
        this.bloodPressureViewMapper = bloodPressureViewMapper;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public List<TrashedBloodPressureView> all() {
        return bloodPressureRepository.trashed().stream()
                .map(bloodPressureViewMapper::trashedViewOf)
                .toList();
    }

    public void moveToTrash(BloodPressureId id) {
        BloodPressureMeasurement measurement = bloodPressureRepository.get(id);
        LocalDate today = LocalDate.now(clock);
        BloodPressureMeasurement trashed = measurement.trashed(today);
        bloodPressureRepository.save(trashed);
    }

    public void restore(BloodPressureId id) {
        BloodPressureMeasurement measurement = bloodPressureRepository.get(id);
        BloodPressureMeasurement restored = measurement.restored();
        bloodPressureRepository.save(restored);
    }

    public void empty() {
        List<BloodPressureMeasurement> trashed = bloodPressureRepository.trashed();
        trashed.stream().map(BloodPressureMeasurement::id).forEach(bloodPressureRepository::remove);
    }

    public void purgeExpired() {
        LocalDate today = LocalDate.now(clock);
        List<BloodPressureMeasurement> trashed = bloodPressureRepository.trashed();
        trashed.stream()
                .filter(measurement -> measurement.trash().isDueForPurge(today))
                .map(BloodPressureMeasurement::id)
                .forEach(bloodPressureRepository::remove);
    }
}
