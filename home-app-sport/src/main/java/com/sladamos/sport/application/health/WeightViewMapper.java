package com.sladamos.sport.application.health;

import com.sladamos.sport.domain.health.WeightDetails;
import com.sladamos.sport.domain.health.WeightMeasurement;
import com.sladamos.sport.domain.trash.TrashMark;
import org.springframework.stereotype.Component;

@Component
public class WeightViewMapper {

    public WeightView viewOf(WeightMeasurement measurement) {
        WeightDetails details = measurement.details();
        return new WeightView(
                measurement.id().value(), details.day(), details.weight().grams());
    }

    public TrashedWeightView trashedViewOf(WeightMeasurement measurement) {
        WeightDetails details = measurement.details();
        TrashMark trash = measurement.trash();
        return new TrashedWeightView(
                measurement.id().value(),
                details.day(),
                details.weight().grams(),
                trash.trashedOn().orElseThrow(),
                trash.purgedOn().orElseThrow());
    }
}
