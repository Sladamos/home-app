package com.sladamos.sport.application.health;

import com.sladamos.sport.application.PutOutcome;
import com.sladamos.sport.domain.health.BloodPressureDetails;
import com.sladamos.sport.domain.health.BloodPressureId;
import com.sladamos.sport.domain.health.BloodPressureMeasurement;
import com.sladamos.sport.domain.health.BloodPressureRepository;
import com.sladamos.sport.domain.trash.TrashMark;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class SportBloodPressureService {

    private final BloodPressureRepository bloodPressureRepository;
    private final BloodPressureViewMapper bloodPressureViewMapper;

    public SportBloodPressureService(
            BloodPressureRepository bloodPressureRepository, BloodPressureViewMapper bloodPressureViewMapper) {
        this.bloodPressureRepository = bloodPressureRepository;
        this.bloodPressureViewMapper = bloodPressureViewMapper;
    }

    @Transactional(readOnly = true)
    public List<BloodPressureView> all() {
        return bloodPressureRepository.active().stream()
                .map(bloodPressureViewMapper::viewOf)
                .toList();
    }

    @Transactional(readOnly = true)
    public BloodPressureView bloodPressure(BloodPressureId id) {
        BloodPressureMeasurement measurement = bloodPressureRepository.get(id);
        return bloodPressureViewMapper.viewOf(measurement);
    }

    public PutOutcome put(PutBloodPressureCommand command) {
        Optional<BloodPressureMeasurement> existing = bloodPressureRepository.findById(command.id());
        BloodPressureMeasurement measurement = existing.map(known -> known.changed(command.details()))
                .orElseGet(() ->
                        new BloodPressureMeasurement(command.id(), command.details(), new TrashMark(Optional.empty())));
        bloodPressureRepository.save(measurement);
        return existing.isPresent() ? PutOutcome.ALREADY_EXISTED : PutOutcome.CREATED;
    }

    public void change(ChangeBloodPressureCommand command) {
        BloodPressureMeasurement measurement = bloodPressureRepository.get(command.id());
        BloodPressureDetails details = command.changes().appliedTo(measurement.details());
        BloodPressureMeasurement changed = measurement.changed(details);
        bloodPressureRepository.save(changed);
    }
}
