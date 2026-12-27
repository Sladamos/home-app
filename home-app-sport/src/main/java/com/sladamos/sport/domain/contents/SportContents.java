package com.sladamos.sport.domain.contents;

import com.sladamos.sport.domain.chess.ChessLogin;
import com.sladamos.sport.domain.exception.InvalidSportValueException;
import com.sladamos.sport.domain.health.BloodPressureMeasurement;
import com.sladamos.sport.domain.health.WeightMeasurement;
import com.sladamos.sport.domain.sailing.Cruise;
import com.sladamos.sport.domain.swim.Swim;
import java.util.List;
import java.util.Optional;

public record SportContents(
        List<Swim> swims,
        List<WeightMeasurement> weights,
        List<BloodPressureMeasurement> bloodPressures,
        GymContents gym,
        TrailContents trails,
        List<Cruise> cruises,
        Optional<ChessLogin> chessLogin) {

    public SportContents {
        swims = List.copyOf(swims);
        weights = List.copyOf(weights);
        bloodPressures = List.copyOf(bloodPressures);
        gym = gym == null ? new GymContents(List.of(), List.of(), List.of()) : gym;
        trails = trails == null ? new TrailContents(List.of(), List.of(), List.of()) : trails;
        cruises = cruises == null ? List.of() : List.copyOf(cruises);
        chessLogin = chessLogin == null ? Optional.empty() : chessLogin;
        if (twoWeightsOnOneDay(weights)) {
            throw new InvalidSportValueException("sport.validation.contents");
        }
    }

    private boolean twoWeightsOnOneDay(List<WeightMeasurement> measurements) {
        return measurements.stream()
                .anyMatch(measurement -> measurements.stream().anyMatch(other -> measurement.takesTheDayOf(other)));
    }
}
