package com.sladamos.sport.infrastructure.persistence;

import com.sladamos.sport.domain.health.Weight;
import com.sladamos.sport.domain.health.WeightDetails;
import com.sladamos.sport.domain.health.WeightId;
import com.sladamos.sport.domain.health.WeightMeasurement;
import com.sladamos.sport.domain.trash.TrashMark;
import java.util.Optional;
import org.springframework.stereotype.Component;

@Component
public class WeightPersistenceMapper {

    public WeightMeasurement toWeight(WeightJpaEntity entity) {
        WeightDetails details = new WeightDetails(entity.getMeasuredOn(), new Weight(entity.getWeightGrams()));
        TrashMark trash = new TrashMark(Optional.ofNullable(entity.getTrashedOn()));
        return new WeightMeasurement(new WeightId(entity.getId()), details, trash);
    }

    public void copy(WeightMeasurement measurement, WeightJpaEntity entity) {
        WeightDetails details = measurement.details();
        entity.setMeasuredOn(details.day());
        entity.setWeightGrams(details.weight().grams());
        entity.setTrashedOn(measurement.trash().trashedOn().orElse(null));
    }
}
