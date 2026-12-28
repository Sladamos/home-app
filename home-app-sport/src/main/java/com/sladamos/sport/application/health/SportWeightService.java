package com.sladamos.sport.application.health;

import com.sladamos.sport.application.PutOutcome;
import com.sladamos.sport.domain.health.WeightDetails;
import com.sladamos.sport.domain.health.WeightId;
import com.sladamos.sport.domain.health.WeightMeasurement;
import com.sladamos.sport.domain.health.WeightRepository;
import com.sladamos.sport.domain.trash.TrashMark;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class SportWeightService {

    private final WeightRepository weightRepository;
    private final WeightDayService weightDayService;
    private final WeightViewMapper weightViewMapper;

    public SportWeightService(
            WeightRepository weightRepository, WeightDayService weightDayService, WeightViewMapper weightViewMapper) {
        this.weightRepository = weightRepository;
        this.weightDayService = weightDayService;
        this.weightViewMapper = weightViewMapper;
    }

    @Transactional(readOnly = true)
    public List<WeightView> all() {
        return weightRepository.active().stream().map(weightViewMapper::viewOf).toList();
    }

    @Transactional(readOnly = true)
    public WeightView weight(WeightId id) {
        WeightMeasurement measurement = weightRepository.get(id);
        return weightViewMapper.viewOf(measurement);
    }

    public PutOutcome put(PutWeightCommand command) {
        Optional<WeightMeasurement> existing = weightRepository.findById(command.id());
        WeightMeasurement measurement = existing.map(known -> known.changed(command.details()))
                .orElseGet(
                        () -> new WeightMeasurement(command.id(), command.details(), new TrashMark(Optional.empty())));
        weightDayService.saveOnAFreeDay(measurement);
        return existing.isPresent() ? PutOutcome.ALREADY_EXISTED : PutOutcome.CREATED;
    }

    public void change(ChangeWeightCommand command) {
        WeightMeasurement measurement = weightRepository.get(command.id());
        WeightDetails details = command.changes().appliedTo(measurement.details());
        WeightMeasurement changed = measurement.changed(details);
        weightDayService.saveOnAFreeDay(changed);
    }
}
