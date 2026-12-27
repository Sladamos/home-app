package com.sladamos.sport.domain.gym;

import com.sladamos.sport.domain.exception.InvalidSportValueException;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;

public record TrainingPlanDetails(String name, List<PlanDay> days) {

    public static final int LONGEST_NAME = 100;
    private static final int MOST_DAYS = 7;

    public TrainingPlanDetails {
        name = name == null ? "" : name.strip();
        days = days == null ? List.of() : List.copyOf(days);
        if (name.isEmpty() || name.length() > LONGEST_NAME) {
            throw new InvalidSportValueException("sport.validation.planName");
        }
        if (days.isEmpty() || days.size() > MOST_DAYS || twoDaysNamedAlike(days)) {
            throw new InvalidSportValueException("sport.validation.planDays");
        }
    }

    public ExercisesInUse exercises() {
        Set<ExerciseId> ids = days.stream()
                .flatMap(day -> day.exercises().stream())
                .map(PlanExercise::exercise)
                .collect(Collectors.toSet());
        return new ExercisesInUse(ids);
    }

    private boolean twoDaysNamedAlike(List<PlanDay> planDays) {
        long names = planDays.stream()
                .map(day -> day.name().toLowerCase(Locale.ROOT))
                .distinct()
                .count();
        return names < planDays.size();
    }
}
