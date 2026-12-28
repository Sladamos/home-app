package com.sladamos.sport.application.health;

import com.sladamos.sport.domain.health.WeightId;
import com.sladamos.sport.domain.health.WeightMeasurement;
import com.sladamos.sport.domain.health.WeightRepository;
import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class SportWeightTrashService {

    private final WeightRepository weightRepository;
    private final WeightDayService weightDayService;
    private final WeightViewMapper weightViewMapper;
    private final Clock clock;

    public SportWeightTrashService(
            WeightRepository weightRepository,
            WeightDayService weightDayService,
            WeightViewMapper weightViewMapper,
            @Qualifier("sportClock") Clock clock) {
        this.weightRepository = weightRepository;
        this.weightDayService = weightDayService;
        this.weightViewMapper = weightViewMapper;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public List<TrashedWeightView> all() {
        return weightRepository.trashed().stream()
                .map(weightViewMapper::trashedViewOf)
                .toList();
    }

    public void moveToTrash(WeightId id) {
        WeightMeasurement measurement = weightRepository.get(id);
        LocalDate today = LocalDate.now(clock);
        WeightMeasurement trashed = measurement.trashed(today);
        weightRepository.save(trashed);
    }

    public void restore(WeightId id) {
        WeightMeasurement measurement = weightRepository.get(id);
        WeightMeasurement restored = measurement.restored();
        weightDayService.saveOnAFreeDay(restored);
    }

    public void empty() {
        List<WeightMeasurement> trashed = weightRepository.trashed();
        trashed.stream().map(WeightMeasurement::id).forEach(weightRepository::remove);
    }

    public void purgeExpired() {
        LocalDate today = LocalDate.now(clock);
        List<WeightMeasurement> trashed = weightRepository.trashed();
        trashed.stream()
                .filter(measurement -> measurement.trash().isDueForPurge(today))
                .map(WeightMeasurement::id)
                .forEach(weightRepository::remove);
    }
}
