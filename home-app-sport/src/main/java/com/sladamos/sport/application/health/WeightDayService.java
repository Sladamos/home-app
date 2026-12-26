package com.sladamos.sport.application.health;

import com.sladamos.sport.domain.exception.SportRuleViolationException;
import com.sladamos.sport.domain.health.WeightMeasurement;
import com.sladamos.sport.domain.health.WeightRepository;
import java.util.List;
import org.springframework.stereotype.Service;

@Service
public class WeightDayService {

    private final WeightRepository weightRepository;

    public WeightDayService(WeightRepository weightRepository) {
        this.weightRepository = weightRepository;
    }

    public void saveOnAFreeDay(WeightMeasurement measurement) {
        List<WeightMeasurement> sameDay =
                weightRepository.activeOn(measurement.details().day());
        if (sameDay.stream().anyMatch(measurement::takesTheDayOf)) {
            throw new SportRuleViolationException("sport.weight.dayTaken");
        }
        weightRepository.save(measurement);
    }
}
