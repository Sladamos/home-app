package com.sladamos.sport.infrastructure.persistence;

import com.sladamos.sport.domain.health.BloodPressureDetails;
import com.sladamos.sport.domain.health.BloodPressureId;
import com.sladamos.sport.domain.health.BloodPressureMeasurement;
import com.sladamos.sport.domain.health.BloodPressureReading;
import com.sladamos.sport.domain.trash.TrashMark;
import java.util.Optional;
import org.springframework.stereotype.Component;

@Component
public class BloodPressurePersistenceMapper {

    public BloodPressureMeasurement toBloodPressure(BloodPressureJpaEntity entity) {
        BloodPressureReading reading = new BloodPressureReading(
                entity.getSystolic(), entity.getDiastolic(), Optional.ofNullable(entity.getPulse()));
        BloodPressureDetails details = new BloodPressureDetails(entity.getMeasuredAt(), reading);
        TrashMark trash = new TrashMark(Optional.ofNullable(entity.getTrashedOn()));
        return new BloodPressureMeasurement(new BloodPressureId(entity.getId()), details, trash);
    }

    public void copy(BloodPressureMeasurement measurement, BloodPressureJpaEntity entity) {
        BloodPressureDetails details = measurement.details();
        BloodPressureReading reading = details.reading();
        entity.setMeasuredAt(details.measuredAt());
        entity.setSystolic(reading.systolic());
        entity.setDiastolic(reading.diastolic());
        entity.setPulse(reading.pulse().orElse(null));
        entity.setTrashedOn(measurement.trash().trashedOn().orElse(null));
    }
}
