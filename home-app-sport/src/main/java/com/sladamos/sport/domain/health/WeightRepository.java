package com.sladamos.sport.domain.health;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface WeightRepository {

    List<WeightMeasurement> all();

    List<WeightMeasurement> active();

    List<WeightMeasurement> trashed();

    List<WeightMeasurement> activeOn(LocalDate day);

    Optional<WeightMeasurement> findById(WeightId id);

    WeightMeasurement get(WeightId id);

    void save(WeightMeasurement measurement);

    void remove(WeightId id);
}
