package com.sladamos.sport.application.health;

import com.sladamos.sport.domain.health.BloodPressureDetails;
import com.sladamos.sport.domain.health.BloodPressureMeasurement;
import com.sladamos.sport.domain.health.BloodPressureReading;
import com.sladamos.sport.domain.trash.TrashMark;
import org.springframework.stereotype.Component;

@Component
public class BloodPressureViewMapper {

    public BloodPressureView viewOf(BloodPressureMeasurement measurement) {
        BloodPressureDetails details = measurement.details();
        BloodPressureReadingView reading = readingViewOf(details.reading());
        return new BloodPressureView(measurement.id().value(), details.measuredAt(), reading);
    }

    public TrashedBloodPressureView trashedViewOf(BloodPressureMeasurement measurement) {
        BloodPressureDetails details = measurement.details();
        TrashMark trash = measurement.trash();
        BloodPressureReadingView reading = readingViewOf(details.reading());
        return new TrashedBloodPressureView(
                measurement.id().value(),
                details.measuredAt(),
                reading,
                trash.trashedOn().orElseThrow(),
                trash.purgedOn().orElseThrow());
    }

    private BloodPressureReadingView readingViewOf(BloodPressureReading reading) {
        return new BloodPressureReadingView(
                reading.systolic(), reading.diastolic(), reading.pulse().orElse(null));
    }
}
