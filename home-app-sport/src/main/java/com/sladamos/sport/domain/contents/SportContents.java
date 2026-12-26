package com.sladamos.sport.domain.contents;

import com.sladamos.sport.domain.exception.InvalidSportValueException;
import com.sladamos.sport.domain.health.BloodPressureMeasurement;
import com.sladamos.sport.domain.health.WeightMeasurement;
import com.sladamos.sport.domain.swim.Swim;
import java.util.List;

public record SportContents(
        List<Swim> swims, List<WeightMeasurement> weights, List<BloodPressureMeasurement> bloodPressures) {

    public SportContents {
        swims = List.copyOf(swims);
        weights = List.copyOf(weights);
        bloodPressures = List.copyOf(bloodPressures);
        if (twoWeightsOnOneDay(weights)) {
            throw new InvalidSportValueException("sport.validation.contents");
        }
    }

    private boolean twoWeightsOnOneDay(List<WeightMeasurement> measurements) {
        return measurements.stream()
                .anyMatch(measurement -> measurements.stream().anyMatch(other -> measurement.takesTheDayOf(other)));
    }
}
