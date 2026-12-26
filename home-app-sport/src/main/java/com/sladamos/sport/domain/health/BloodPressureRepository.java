package com.sladamos.sport.domain.health;

import java.util.List;
import java.util.Optional;

public interface BloodPressureRepository {

    List<BloodPressureMeasurement> all();

    List<BloodPressureMeasurement> active();

    List<BloodPressureMeasurement> trashed();

    Optional<BloodPressureMeasurement> findById(BloodPressureId id);

    BloodPressureMeasurement get(BloodPressureId id);

    void save(BloodPressureMeasurement measurement);

    void remove(BloodPressureId id);
}
