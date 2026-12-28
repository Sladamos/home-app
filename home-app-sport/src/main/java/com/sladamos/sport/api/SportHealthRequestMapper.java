package com.sladamos.sport.api;

import com.sladamos.sport.api.request.BloodPressureReadingRequest;
import com.sladamos.sport.api.request.PatchBloodPressureRequest;
import com.sladamos.sport.api.request.PatchWeightRequest;
import com.sladamos.sport.api.request.PutBloodPressureRequest;
import com.sladamos.sport.api.request.PutWeightRequest;
import com.sladamos.sport.application.health.ChangeBloodPressureCommand;
import com.sladamos.sport.application.health.ChangeWeightCommand;
import com.sladamos.sport.application.health.PutBloodPressureCommand;
import com.sladamos.sport.application.health.PutWeightCommand;
import com.sladamos.sport.domain.health.BloodPressureChanges;
import com.sladamos.sport.domain.health.BloodPressureDetails;
import com.sladamos.sport.domain.health.BloodPressureId;
import com.sladamos.sport.domain.health.BloodPressureReading;
import com.sladamos.sport.domain.health.Weight;
import com.sladamos.sport.domain.health.WeightChanges;
import com.sladamos.sport.domain.health.WeightDetails;
import com.sladamos.sport.domain.health.WeightId;
import java.util.Optional;
import org.springframework.stereotype.Component;

@Component
public class SportHealthRequestMapper {

    public PutWeightCommand putWeightCommand(WeightId id, PutWeightRequest request) {
        Weight weight = Optional.ofNullable(request.grams()).map(Weight::new).orElse(null);
        return new PutWeightCommand(id, new WeightDetails(request.day(), weight));
    }

    public ChangeWeightCommand changeWeightCommand(WeightId id, PatchWeightRequest request) {
        WeightChanges changes = new WeightChanges(
                Optional.ofNullable(request.day()),
                Optional.ofNullable(request.grams()).map(Weight::new));
        return new ChangeWeightCommand(id, changes);
    }

    public PutBloodPressureCommand putBloodPressureCommand(BloodPressureId id, PutBloodPressureRequest request) {
        BloodPressureReading reading =
                Optional.ofNullable(request.reading()).map(this::readingOf).orElse(null);
        BloodPressureDetails details = new BloodPressureDetails(request.measuredAt(), reading);
        return new PutBloodPressureCommand(id, details);
    }

    public ChangeBloodPressureCommand changeBloodPressureCommand(
            BloodPressureId id, PatchBloodPressureRequest request) {
        BloodPressureChanges changes = new BloodPressureChanges(
                Optional.ofNullable(request.measuredAt()),
                Optional.ofNullable(request.reading()).map(this::readingOf));
        return new ChangeBloodPressureCommand(id, changes);
    }

    private BloodPressureReading readingOf(BloodPressureReadingRequest request) {
        int systolic = Optional.ofNullable(request.systolic()).orElse(0);
        int diastolic = Optional.ofNullable(request.diastolic()).orElse(0);
        return new BloodPressureReading(systolic, diastolic, Optional.ofNullable(request.pulse()));
    }
}
