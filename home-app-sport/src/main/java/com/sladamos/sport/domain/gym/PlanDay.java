package com.sladamos.sport.domain.gym;

import com.sladamos.sport.domain.exception.InvalidSportValueException;
import java.time.DayOfWeek;
import java.util.List;

public record PlanDay(String name, DayOfWeek weekday, List<PlanExercise> exercises) {

    public static final int LONGEST_NAME = 60;
    private static final int MOST_EXERCISES = 30;

    public PlanDay {
        name = name == null ? "" : name.strip();
        exercises = exercises == null ? List.of() : List.copyOf(exercises);
        if (name.isEmpty() || name.length() > LONGEST_NAME) {
            throw new InvalidSportValueException("sport.validation.planDayName");
        }
        if (weekday == null) {
            throw new InvalidSportValueException("sport.validation.planWeekday");
        }
        if (exercises.size() > MOST_EXERCISES) {
            throw new InvalidSportValueException("sport.validation.planExercises");
        }
    }

    public boolean isNamedLike(PlanDay other) {
        return name.equalsIgnoreCase(other.name());
    }
}
